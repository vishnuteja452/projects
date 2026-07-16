import { getSupabase } from '../../_lib/supabase.js';
import cookie from 'cookie';

export default async function handler(req, res) {
  if (req.method !== 'GET') return res.status(405).json({ error: 'method_not_allowed' });

  const cookies = cookie.parse(req.headers.cookie || '');
  const token = cookies['sb-access-token'];

  if (!token) {
    return res.status(401).json({ error: 'unauthorized' });
  }

  const supabase = getSupabase();
  const { data: { user }, error: userError } = await supabase.auth.getUser(token);

  if (userError || !user) {
    return res.status(401).json({ error: 'unauthorized' });
  }

  // Fetch snaps for this user
  const { data: snaps, error } = await supabase
    .from('snaps')
    .select('id, slug, type, language, expires_at, created_at, view_count, is_burned, has_password')
    .eq('user_id', user.id)
    .order('created_at', { ascending: false });

  if (error) {
    console.error('Failed to fetch snaps:', error);
    return res.status(500).json({ error: 'Failed to fetch snaps' });
  }

  return res.status(200).json({ snaps });
}
