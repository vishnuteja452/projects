import { getSupabase } from '../../../_lib/supabase.js';
import { checkRateLimit } from '../../../_lib/rate-limit.js';
import { handleError, NotFoundError, BurnedError, PasswordRequiredError } from '../../../_lib/errors.js';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'GET') return res.status(405).json({ error: 'method_not_allowed' });
  
  try {
    await checkRateLimit(req, 'read');
    
    const { id } = req.query;
    const supabase = getSupabase();
    if(!supabase) throw new Error("Supabase client not initialized.");
    
    const { data: snap } = await supabase.from('snaps')
      .select('*')
      .or(`id.eq.${id},slug.eq.${id}`)
      .single();
      
    if (!snap) throw new NotFoundError();
    if (new Date(snap.expires_at) < new Date()) throw new NotFoundError();
    if (snap.is_burned) throw new BurnedError();
    if (snap.has_password) throw new PasswordRequiredError();
    if (snap.type !== 'text') throw new Error("Raw view only supported for text snaps");
    
    // Note: We return the base64 ciphertext. Client must decrypt.
    res.setHeader('Content-Type', 'text/plain');
    return res.status(200).send(snap.encrypted_content);
  } catch (error) {
    return handleError(res, error);
  }
}
