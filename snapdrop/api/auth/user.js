import { getSupabase } from '../../_lib/supabase.js';
import cookie from 'cookie';

export default async function handler(req, res) {
  if (req.method !== 'GET') return res.status(405).json({ error: 'method_not_allowed' });

  const cookies = cookie.parse(req.headers.cookie || '');
  const token = cookies['sb-access-token'];

  if (!token) {
    return res.status(401).json({ user: null });
  }

  const supabase = getSupabase();
  const { data: { user }, error } = await supabase.auth.getUser(token);

  if (error || !user) {
    return res.status(401).json({ user: null });
  }

  return res.status(200).json({ 
    user: {
      id: user.id,
      email: user.email,
      name: user.user_metadata?.full_name,
      avatar: user.user_metadata?.avatar_url
    }
  });
}
