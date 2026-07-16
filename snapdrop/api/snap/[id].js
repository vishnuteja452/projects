import { getSupabase } from '../../_lib/supabase.js';
import { del } from '@vercel/blob';
import { checkRateLimit } from '../../_lib/rate-limit.js';
import { handleError, NotFoundError, BurnedError, PasswordRequiredError } from '../../_lib/errors.js';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, DELETE, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') return res.status(200).end();
  
  try {
    const { id } = req.query;
    if (!id) throw new NotFoundError();
    
    const supabase = getSupabase();
    if(!supabase) throw new Error("Supabase client not initialized.");
    
    // Look up by id or slug
    const { data: snap } = await supabase.from('snaps')
      .select('*')
      .or(`id.eq.${id},slug.eq.${id}`)
      .single();
      
    if (!snap) throw new NotFoundError();
    
    // Check expiry
    if (new Date(snap.expires_at) < new Date()) {
      throw new NotFoundError();
    }
    
    if (req.method === 'GET') {
      await checkRateLimit(req, 'read');
      
      if (snap.is_burned) throw new BurnedError();
      
      const newViewCount = (snap.view_count || 0) + 1;
      
      // Update view count
      await supabase.from('snaps').update({ view_count: newViewCount }).eq('id', snap.id);
      
      if (snap.has_password) {
        throw new PasswordRequiredError();
      }
      
      // Handle burn after reading (mark as burned if this is the first view)
      if (snap.burn_after_read && snap.view_count === 0) {
          // It will be burned on the next fetch, but we return it this time.
          // Wait, the client might fetch multiple times or refresh. Let's just return it, 
          // but we already updated view_count to 1. So next time view_count > 0, it should be burned.
          // Actually, let's just mark it burned now in the DB, so subsequent fetches fail.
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
      
    } else if (req.method === 'DELETE') {
      // Allow burning a snap prematurely
      await supabase.from('snaps').update({ is_burned: true }).eq('id', snap.id);
      
      // If files, we should delete them from Vercel Blob
      if (snap.type === 'file' && snap.files) {
        for(const f of snap.files) {
          if(f.url) await del(f.url);
        }
      }
      return res.status(204).end();
    } else {
      return res.status(405).json({ error: 'method_not_allowed' });
    }
  } catch (error) {
    return handleError(res, error);
  }
}
