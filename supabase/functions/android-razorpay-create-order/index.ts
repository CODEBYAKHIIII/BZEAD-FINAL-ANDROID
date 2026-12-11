// Android-only Razorpay order creation. Existing website functions are not modified.
function trimSlash(value: string): string { while (value.endsWith('/')) value=value.slice(0,-1); return value; }
function getCors(req: Request) {
  const origin=req.headers.get('origin')||''; const allowed=['https://localhost','capacitor://localhost','ionic://localhost'];
  return {'Access-Control-Allow-Origin':allowed.includes(origin)?origin:'https://localhost','Access-Control-Allow-Headers':'authorization, x-client-info, apikey, content-type','Access-Control-Allow-Methods':'POST, OPTIONS'};
}
Deno.serve(async (req: Request) => {
 const cors=getCors(req); const reply=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers:{...cors,'Content-Type':'application/json'}});
 if(req.method==='OPTIONS') return new Response('ok',{headers:cors}); if(req.method!=='POST') return reply({error:'Method not allowed'},405);
 try {
  const auth=req.headers.get('Authorization')||''; if(!auth.startsWith('Bearer ')) return reply({error:'Authentication required'},401);
  const url=trimSlash(Deno.env.get('SUPABASE_URL')||''); const service=Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')||'';
  const userRes=await fetch(url+'/auth/v1/user',{headers:{apikey:service,Authorization:auth}}); if(!userRes.ok) return reply({error:'Invalid authentication token'},401);
  const user=await userRes.json() as {id?:string}; if(!user.id) return reply({error:'Invalid authentication token'},401);
  const keyId=Deno.env.get('RAZORPAY_KEY_ID')?.trim(); const secret=Deno.env.get('RAZORPAY_KEY_SECRET')?.trim(); if(!keyId||!secret) return reply({error:'Razorpay is not configured'},500);
  const body=await req.json().catch(()=>null) as Record<string,unknown>|null; if(!body) return reply({error:'Invalid JSON body'},400);
  const currency=String(body.currency||'').toUpperCase(); const amount=Number(body.amount);
  if(!/^[A-Z]{3}$/.test(currency)) return reply({error:'Invalid currency code'},400);
  if(!Number.isSafeInteger(amount)||amount<=0||amount>50_000_000) return reply({error:'Invalid payment amount'},400);
  const receipt='bza_'+crypto.randomUUID().replace(/-/g,'').slice(0,28);
  const notes={source:'bzead_android',user_id:user.id,item_count:String(body.item_count||'')};
  const r=await fetch('https://api.razorpay.com/v1/orders',{method:'POST',headers:{'Content-Type':'application/json',Authorization:'Basic '+btoa(keyId+':'+secret)},body:JSON.stringify({amount,currency,receipt,notes})});
  const order=await r.json().catch(()=>({})) as {id?:string;amount?:number;currency?:string};
  if(!r.ok||!order.id){console.error('[android-razorpay-create-order] Razorpay API failure',r.status,order);return reply({error:'Unable to initialize Razorpay payment'},502);}
  if(order.amount!==amount||String(order.currency).toUpperCase()!==currency) return reply({error:'Razorpay returned unexpected amount or currency'},502);
  return reply({orderId:order.id,keyId,amount:order.amount,currency:order.currency});
 } catch(e){console.error('[android-razorpay-create-order]',e);return reply({error:'Unable to initialize payment'},500);}
});
