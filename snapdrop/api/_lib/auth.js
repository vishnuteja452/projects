import { getSupabase } from './supabase.js';
import cookie from 'cookie';

/**
 * Extracts the user ID from the secure HttpOnly cookie if present and valid.
 * @param {Request} req
 * @returns {Promise<string|null>} user_id or null
 */
export async function getUserIdFromCookie(req) {
  try {
    const cookies = cookie.parse(req.headers.cookie || '');
    const token = cookies['sb-access-token'];
    
    if (!token) return null;

    const supabase = getSupabase();
    const { data: { user }, error } = await supabase.auth.getUser(token);
    
    if (error || !user) return null;
    return user.id;
  } catch (err) {
    console.error('Error reading auth cookie:', err);
    return null;
  }
}
