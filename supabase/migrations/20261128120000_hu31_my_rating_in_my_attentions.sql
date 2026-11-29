-- HU-31: the patient's history of attentions shows the rating they gave. The list is
-- «Mis atenciones» of HT-26 and HT-27, already paginated and ordered from the most
-- recent; what it lacks is the rating, which also marks which completed attentions
-- are still unrated. docs/decisions.md, 2026-11-28, HU-31.

set search_path = public, extensions;

-- The return type changes, so the function is dropped and created again. The body is
-- the one of 20261104135622 with the caller's own rating appended. The join is pinned
-- to auth.uid(): a row of reviews reaches this list only as what its reader wrote,
-- never as what the other party wrote about them (INV-17). A definer for the same
-- reason as before, and because reviews is readable only by its author since HU-29.
drop function public.my_attentions(public.user_role, int, int);

create function public.my_attentions(
    p_role public.user_role,
    p_limit int default 20,
    p_offset int default 0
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
    my_rating integer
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
        mine.rating::integer as my_rating
    from public.services s
    join public.service_requests r on r.id = s.request_id
    join public.service_types t on t.id = r.service_type_id
    join public.profiles c
        on c.id = case when p_role = 'PATIENT' then s.professional_id else s.patient_id end
    left join public.reviews mine
        on mine.service_id = s.id
       and mine.author_id = (select auth.uid())
    where (p_role = 'PATIENT' and s.patient_id = (select auth.uid()))
       or (p_role = 'PROFESSIONAL' and s.professional_id = (select auth.uid()))
    order by s.created_at desc, s.id desc
    limit least(greatest(coalesce(p_limit, 20), 0), 100)
    offset greatest(coalesce(p_offset, 0), 0);
$$;

revoke all on function public.my_attentions(public.user_role, int, int) from public, anon;
grant execute on function public.my_attentions(public.user_role, int, int) to authenticated;
