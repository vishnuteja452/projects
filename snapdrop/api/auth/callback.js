import { getSupabase } from '../../_lib/supabase.js';
import cookie from 'cookie';

export default async function handler(req, res) {
  const { code } = req.query;

  if (code) {
    const supabase = getSupabase();
    const { data, error } = await supabase.auth.exchangeCodeForSession(code);
    
    if (error) {
      console.error('Auth Callback Error:', error);
      return res.redirect('/?error=auth_failed');
    }

    // Set HttpOnly cookies for session
    const authCookie = cookie.serialize('sb-access-token', data.session.access_token, {
      httpOnly: true,
      secure: process.env.NODE_ENV !== 'development',
      sameSite: 'lax',
      path: '/',
      maxAge: data.session.expires_in
    });
    
    const refreshCookie = cookie.serialize('sb-refresh-token', data.session.refresh_token, {
      httpOnly: true,
      secure: process.env.NODE_ENV !== 'development',
      sameSite: 'lax',
      path: '/',
      maxAge: 60 * 60 * 24 * 30 // 30 days
    });

    res.setHeader('Set-Cookie', [authCookie, refreshCookie]);
    return res.redirect('/dashboard.html');
  }

  return res.redirect('/');
}
