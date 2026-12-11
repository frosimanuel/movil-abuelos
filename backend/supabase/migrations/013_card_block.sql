-- ============================================================================
-- 013 — Block payment-card numbers on the phone's web pages
--
-- 1. elders.block_card_entry   The family can turn the block off for a real
--                              bank visit. On by default. The phone reads it
--                              only when the column exists, so an older app
--                              build keeps working against this database and
--                              an older database never clears the phone's value.
-- 2. elder_alert_raise         A blocked card reuses the estafa alert. The
--                              phone still sends only the kind, never the
--                              digits. p_serious = true is the fixed sentence
--                              for the card; p_serious = false stays the
--                              sentence for something she said out loud.
--                              That is a seventh fixed sentence, so at most
--                              7 rows per elder every 10 minutes.
--
-- Same trust model as 002. Safe to run more than once.
-- ============================================================================

alter table public.elders
    add column if not exists block_card_entry boolean not null default true;

-- Writes one alert with a fixed sentence. Returns true when a row was written and
-- false when the same sentence was already written for that elder in the last
-- 10 minutes. Errors: 42501 for an elder outside the family, 22023 for an unknown kind.
create or replace function public.elder_alert_raise(
    p_elder_id text, p_kind text, p_serious boolean default false)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_serious boolean := coalesce(p_serious, false);
    v_message text;
begin
    if p_elder_id is null or not public.abuelo_is_pilot_elder(p_elder_id) then
        raise exception 'unknown elder' using errcode = '42501';
    end if;
    if p_kind is null or p_kind not in ('caida', 'salud', 'perdido', 'estafa') then
        raise exception 'unknown alert kind' using errcode = '22023';
    end if;
    v_message := case
        when p_kind = 'caida' and v_serious then 'Ha dicho en su móvil que se ha caído y no puede levantarse.'
        when p_kind = 'caida' then 'Ha dicho en su móvil que se ha caído.'
        when p_kind = 'salud' and v_serious then 'Ha dicho en su móvil que se encuentra muy mal.'
        when p_kind = 'salud' then 'Ha dicho en su móvil que se encuentra mal.'
        when p_kind = 'perdido' then 'Ha dicho en su móvil que se ha perdido.'
        when p_kind = 'estafa' and v_serious then 'Ha intentado escribir un número de tarjeta en una página. Se ha bloqueado.'
        else 'Ha dicho en su móvil que alguien le pide dinero o códigos.'
    end;
    -- One writer per elder at a time, so two calls in parallel cannot both pass the check.
    perform pg_advisory_xact_lock(hashtext('elder_alert:' || p_elder_id));
    if exists (
        select 1 from public.elder_alerts
        where elder_id = p_elder_id
          and kind = p_kind
          and message = v_message
          and created_at > now() - interval '10 minutes'
    ) then
        return false;
    end if;
    insert into public.elder_alerts (elder_id, kind, message) values (p_elder_id, p_kind, v_message);
    return true;
end;
$$;

revoke all on function public.elder_alert_raise(text, text, boolean) from public;
grant execute on function public.elder_alert_raise(text, text, boolean) to anon, authenticated;
