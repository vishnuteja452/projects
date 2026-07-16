import { nanoid } from 'nanoid';
import bcrypt from 'bcryptjs';
import { getSupabase } from './_lib/supabase.js';
import { put } from '@vercel/blob';
import { checkRateLimit } from './_lib/rate-limit.js';
import { handleError, ValidationError, ContentTooLargeError } from './_lib/errors.js';
import { getUserIdFromCookie } from './_lib/auth.js';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'method_not_allowed' });
  
  try {
    await checkRateLimit(req, 'create');
    
    const { files, expiresIn, password, burnAfterRead, slug } = req.body;
    
    if (!files || !Array.isArray(files) || files.length === 0) throw new ValidationError('Files are required.');
    if (files.length > 5) throw new ValidationError('Maximum 5 files allowed.');
    if (slug && !/^[a-zA-Z0-9_-]{1,32}$/.test(slug)) throw new ValidationError('Invalid slug format.');
    
    let totalSize = 0;
    for(const f of files) totalSize += f.size || 0;
    if(totalSize > 25 * 1024 * 1024) throw new ContentTooLargeError('Total file size exceeds 25MB.');
    
    const expiryMap = { '1h': 1, '6h': 6, '24h': 24, '7d': 168, '30d': 720 };
    const hours = expiryMap[expiresIn] || 24;
    const expiresAt = new Date(Date.now() + hours * 3600000).toISOString();
    
    const id = nanoid(8);
    
    let passwordHash = null;
    if (password) {
      passwordHash = await bcrypt.hash(password, 10);
    }
    
    const supabase = getSupabase();
    if(!supabase) throw new Error("Supabase client not initialized.");
    
    if (slug) {
      const { data: existing } = await supabase.from('snaps').select('id').eq('slug', slug).single();
      if (existing) throw new ValidationError('This custom URL is already taken.');
    }
    
    const filesMeta = [];
    
    for(let i=0; i<files.length; i++) {
        const file = files[i];
        const r2Key = `drops/${id}/${i}_${file.name}`;
        
        // Convert base64 ciphertext back to buffer for upload
        const buffer = Buffer.from(file.ciphertext, 'base64');
        
        const { url } = await put(r2Key, buffer, {
          access: 'public',
          contentType: 'application/octet-stream'
        });
        
        filesMeta.push({
            id: i,
            name: file.name,
            size: file.size,
            mimeType: file.mimeType,
            iv: file.iv,
            url: url
        });
    }
    
    const userId = await getUserIdFromCookie(req);

    const { error: dbError } = await supabase.from('snaps').insert({
      id,
      slug: slug || null,
      type: 'file',
      files: filesMeta,
      has_password: !!password,
      password_hash: passwordHash,
      burn_after_read: burnAfterRead || false,
      expires_at: expiresAt,
      view_count: 0,
      is_burned: false,
      user_id: userId
    });
    
    if (dbError) {
      console.error('DB insert error:', dbError);
      throw new Error('Failed to create drop');
    }
    
    const appUrl = process.env.APP_URL || `https://${req.headers.host}`;
    const snapPath = slug ? `/s/${slug}` : `/s/${id}`;
    
    return res.status(201).json({
      id,
      slug: slug || null,
      url: `${appUrl}${snapPath}`,
      expiresAt,
      burnAfterRead: burnAfterRead || false,
    });
  } catch (error) {
    return handleError(res, error);
  }
}
