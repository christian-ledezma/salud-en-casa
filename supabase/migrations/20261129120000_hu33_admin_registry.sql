-- HU-33: the administrator's centralised registry of requests and attentions (RF-13.3).
-- Two views, one per kind of row, so each filters by its own statuses. Nothing from
-- messages, nor the cancellation reason, nor anyone's contact (INV-12, RN-11).
-- docs/decisions.md, 2026-11-29, HU-33.

set search_path = public, extensions;

-- The invoker's policies already let an administrator read every table joined here; the
-- is_admin() filter keeps anyone else from reading other people's rows through the view,
-- as payment_dispute_queue does (2026-11-24, HU-28). A request that reached an attention
-- is listed only as an attention (2026-11-04, HT-27).
create view public.admin_request_registry
with (security_invoker = true) as
select
    r.id as request_id,
    r.status,
    r.modality,
    t.name as service_type_name,
    pp.full_name as patient_name,
    pr.full_name as professional_name,
    r.city,
    r.suggested_budget_bob,
    r.created_at,
    r.scheduled_at,
    -- The date the card shows decides the range (2026-11-28, HU-32).
    coalesce(r.scheduled_at, r.created_at) as card_at,
    offers.offer_count,
    offers.last_offer_bob
from public.service_requests r
join public.service_types t on t.id = r.service_type_id
join public.profiles pp on pp.id = r.patient_id
left join public.profiles pr on pr.id = r.professional_id
cross join lateral (
    select
        count(*)::integer as offer_count,
        (select o.amount_bob
           from public.request_offers o
          where o.request_id = r.id
          order by o.created_at desc, o.id desc
          limit 1) as last_offer_bob
    from public.request_offers o
    where o.request_id = r.id
) offers
where not exists (select 1 from public.services s where s.request_id = r.id)
  and public.is_admin();

revoke all on public.admin_request_registry from anon, authenticated;
grant select on public.admin_request_registry to authenticated;

create view public.admin_attention_registry
with (security_invoker = true) as
select
    s.request_id,
    s.status,
    r.modality,
    t.name as service_type_name,
    pp.full_name as patient_name,
    pr.full_name as professional_name,
    r.city,
    s.final_amount_bob,
    r.created_at as requested_at,
    s.created_at,
    r.scheduled_at,
    s.started_at,
    s.finished_at,
    s.cancelled_at,
    -- Who cancelled, never why: the reason is written for the other party.
    case when s.cancelled_at is null then null else s.cancelled_by = s.patient_id end
        as cancelled_by_patient,
    pay.status as payment_status,
    pay.method as payment_method,
    pay.patient_confirmed_at,
    pay.professional_confirmed_at,
    pay.disputed_at,
    pay.resolved_at,
    (select count(*)::integer from public.request_offers o where o.request_id = r.id) as offer_count,
    coalesce(r.scheduled_at, s.started_at, s.created_at) as card_at
from public.services s
join public.service_requests r on r.id = s.request_id
join public.service_types t on t.id = r.service_type_id
join public.profiles pp on pp.id = s.patient_id
join public.profiles pr on pr.id = s.professional_id
left join public.payments pay on pay.service_id = s.id
where public.is_admin();

revoke all on public.admin_attention_registry from anon, authenticated;
grant select on public.admin_attention_registry to authenticated;
