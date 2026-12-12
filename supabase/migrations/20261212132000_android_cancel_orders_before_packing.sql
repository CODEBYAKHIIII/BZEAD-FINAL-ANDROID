create or replace function public.cancel_order_before_packing_by_user(
  p_order_id uuid,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $function$
declare
  v_uid uuid := auth.uid();
  v_order public.orders%rowtype;
  v_updated_rows integer;
  v_has_shipment boolean := false;
begin
  if v_uid is null then
    return jsonb_build_object('success', false, 'error', 'Not authenticated');
  end if;

  if p_reason is null or length(trim(p_reason)) = 0 then
    return jsonb_build_object('success', false, 'error', 'Cancellation reason required');
  end if;

  select *
    into v_order
  from public.orders
  where id = p_order_id
  for update;

  if v_order.id is null then
    return jsonb_build_object('success', false, 'error', 'Order not found');
  end if;

  if v_order.user_id <> v_uid then
    return jsonb_build_object('success', false, 'error', 'Not your order');
  end if;

  if v_order.status not in ('pending', 'new', 'processing', 'accepted') then
    return jsonb_build_object(
      'success', false,
      'error', 'Cancellation is unavailable after packing. You may refuse delivery if the parcel appears tampered with.'
    );
  end if;

  if coalesce(v_order.admin_label_path, '') <> ''
     or coalesce(v_order.admin_manifest_path, '') <> '' then
    return jsonb_build_object(
      'success', false,
      'error', 'Cancellation is unavailable because the shipping label or manifest has already been generated. You may refuse delivery if the parcel appears tampered with.'
    );
  end if;

  select exists (
    select 1 from public.shiprocket_shipments s where s.order_id = p_order_id
    union all
    select 1 from public.shippo_shipments s where s.order_id = p_order_id
  ) into v_has_shipment;

  if v_has_shipment then
    return jsonb_build_object(
      'success', false,
      'error', 'Cancellation is unavailable because shipment or invoice processing has started. You may refuse delivery if the parcel appears tampered with.'
    );
  end if;

  update public.orders
  set status = 'cancelled',
      cancellation_reason = trim(p_reason),
      cancelled_at = now(),
      cancelled_by = v_uid,
      updated_at = now()
  where id = p_order_id
    and status = v_order.status
    and coalesce(admin_label_path, '') = ''
    and coalesce(admin_manifest_path, '') = '';

  get diagnostics v_updated_rows = row_count;

  if v_updated_rows = 0 then
    return jsonb_build_object(
      'success', false,
      'error', 'Order status changed while cancellation was being processed. Refresh and try again.'
    );
  end if;

  insert into public.order_cancellations (
    order_id, cancelled_by, role, reason, status, refund_status, refund_amount
  ) values (
    p_order_id, v_uid, 'buyer', trim(p_reason), 'cancelled',
    case when coalesce(v_order.total_amount, 0) > 0 then 'pending' else 'not_applicable' end,
    coalesce(v_order.total_amount, 0)
  );

  insert into public.order_status_history (
    order_id, from_status, to_status, changed_by, role, note
  ) values (
    p_order_id, v_order.status, 'cancelled', v_uid, 'buyer',
    'Cancelled by buyer before packing: ' || trim(p_reason)
  );

  return jsonb_build_object(
    'success', true,
    'order_id', p_order_id,
    'from_status', v_order.status,
    'to_status', 'cancelled',
    'refund_status', case when coalesce(v_order.total_amount, 0) > 0 then 'pending' else 'not_applicable' end,
    'refund_amount', coalesce(v_order.total_amount, 0),
    'currency', v_order.currency
  );
end;
$function$;

revoke all on function public.cancel_order_before_packing_by_user(uuid, text) from public;
revoke all on function public.cancel_order_before_packing_by_user(uuid, text) from anon;
grant execute on function public.cancel_order_before_packing_by_user(uuid, text) to authenticated;
