-- HU-32: the professional's history with its income. «Mis atenciones» gains a date range
-- and the payment status of each row, and my_income sums what was collected and what is
-- still to collect over the same range. docs/decisions.md, 2026-11-28, HU-32.

set search_path = public, extensions;

-- The arguments change, so the function is dropped and created again. The body is the one
-- of 20261128120000 with the range and the payment appended. A client that still sends
-- three arguments reaches this one through the defaults.
drop function public.my_attentions(public.user_role, int, int);

create function public.my_attentions(
    p_role public.user_role,
    p_limit int default 20,
    p_offset int default 0,
    p_from timestamptz default null,
    p_to timestamptz default null
)
returns table (
    request_id uuid,
    status public.service_status,
    final_amount_bob numeric,
    service_type_name text,
    counterpart_name text,
    created_at timestamptz,
    scheduled_at timestamptz,
    started_at timestamptz,
    my_rating integer,
    payment_status public.payment_status
)
language sql
stable
security definer
set search_path = ''
as $$
    select
        s.request_id,
        s.status,
        s.final_amount_bob,
        t.name as service_type_name,
        c.full_name as counterpart_name,
        s.created_at,
        r.scheduled_at,
        s.started_at,
        mine.rating::integer as my_rating,
        pay.status as payment_status
    from public.services s
    join public.service_requests r on r.id = s.request_id
    join public.service_types t on t.id = r.service_type_id
    join public.profiles c
        on c.id = case when p_role = 'PATIENT' then s.professional_id else s.patient_id end
    left join public.reviews mine
        on mine.service_id = s.id
       and mine.author_id = (select auth.uid())
    left join public.payments pay on pay.service_id = s.id
    where ((p_role = 'PATIENT' and s.patient_id = (select auth.uid()))
        or (p_role = 'PROFESSIONAL' and s.professional_id = (select auth.uid())))
      -- The date the card shows decides the range (2026-11-04, HT-27).
      and (p_from is null or coalesce(r.scheduled_at, s.started_at, s.created_at) >= p_from)
      and (p_to is null or coalesce(r.scheduled_at, s.started_at, s.created_at) < p_to)
    order by s.created_at desc, s.id desc
    limit least(greatest(coalesce(p_limit, 20), 0), 100)
    offset greatest(coalesce(p_offset, 0), 0);
$$;

revoke all on function public.my_attentions(public.user_role, int, int, timestamptz, timestamptz)
    from public, anon;
grant execute on function public.my_attentions(public.user_role, int, int, timestamptz, timestamptz)
    to authenticated;

-- The sums live in the engine because the list is paginated (RNF-08): adding up a page on
-- the phone would give a false total. Only the caller's attentions as a professional
-- count, never the ones they receive as a patient (INV-17). A definer because
-- service_requests has no policy that lets the professional read an accepted immediate
-- request, the reason my_attentions is one. Collected follows HU-28 (2026-11-24); the
-- amount is the frozen one, whole for the professional (INV-04, INV-10).
create function public.my_income(
    p_from timestamptz default null,
    p_to timestamptz default null
)
returns table (
    collected_bob numeric,
    to_collect_bob numeric
)
language sql
stable
security definer
set search_path = ''
as $$
    select
        coalesce(sum(s.final_amount_bob) filter (
            where pay.status in ('PROFESSIONAL_CONFIRMED', 'BOTH_CONFIRMED', 'RESOLVED_PAID')
        ), 0) as collected_bob,
        coalesce(sum(s.final_amount_bob) filter (
            where pay.status in ('PENDING', 'PATIENT_CONFIRMED', 'DISPUTED')
        ), 0) as to_collect_bob
    from public.services s
    join public.service_requests r on r.id = s.request_id
    join public.payments pay on pay.service_id = s.id
    where s.professional_id = (select auth.uid())
      and s.status = 'COMPLETED'
      and (p_from is null or coalesce(r.scheduled_at, s.started_at, s.created_at) >= p_from)
      and (p_to is null or coalesce(r.scheduled_at, s.started_at, s.created_at) < p_to);
$$;

revoke all on function public.my_income(timestamptz, timestamptz) from public, anon;
grant execute on function public.my_income(timestamptz, timestamptz) to authenticated;
