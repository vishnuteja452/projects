import bcrypt from 'bcryptjs';
import { getSupabase } from '../../../_lib/supabase.js';
import { checkRateLimit } from '../../../_lib/rate-limit.js';
import { handleError, NotFoundError, BurnedError, AppError } from '../../../_lib/errors.js';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'method_not_allowed' });
  
  try {
    await checkRateLimit(req, 'read'); // password attempts count as reads
    
    const { id } = req.query;
    const { password } = req.body;
    
    if (!password) throw new AppError('Password required', 400, 'password_missing');
    
    const supabase = getSupabase();
    if(!supabase) throw new Error("Supabase client not initialized.");
    
    const { data: snap } = await supabase.from('snaps')
      .select('*')
      .or(`id.eq.${id},slug.eq.${id}`)
      .single();
      
    if (!snap) throw new NotFoundError();
    if (new Date(snap.expires_at) < new Date()) throw new NotFoundError();
    if (snap.is_burned) throw new BurnedError();
    
    const isValid = await bcrypt.compare(password, snap.password_hash);
    if (!isValid) throw new AppError('Invalid password', 401, 'invalid_password');
    
    // Mark as burned if needed
    const newViewCount = (snap.view_count || 0) + 1;
    await supabase.from('snaps').update({ view_count: newViewCount }).eq('id', snap.id);
    
    if (snap.burn_after_read && snap.view_count === 0) {
        await supabase.from('snaps').update({ is_burned: true }).eq('id', snap.id);
    } else if (snap.burn_after_read && snap.view_count > 0) {
        throw new BurnedError();
    }
    
    return res.status(200).json({
      id: snap.id,
      type: snap.type,
      encryptedContent: snap.encrypted_content,
      iv: snap.iv,
      language: snap.language,
      expiresAt: snap.expires_at,
      viewCount: newViewCount,
      burnAfterRead: snap.burn_after_read,
      files: snap.files,
      created_at: snap.created_at
    });
  } catch (error) {
    return handleError(res, error);
  }
}
