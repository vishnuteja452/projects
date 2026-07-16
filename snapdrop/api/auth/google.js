import { getSupabase } from '../../_lib/supabase.js';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') return res.status(200).end();

  const supabase = getSupabase();
  const { data, error } = await supabase.auth.signInWithOAuth({
    provider: 'google',
    options: {
      redirectTo: `${process.env.APP_URL || `https://${req.headers.host}`}/api/auth/callback`
    }
  });

  if (error) {
    console.error('Google Auth Error:', error);
    return res.status(500).json({ error: 'Auth Init Failed' });
  }

  // Redirect user to Google
  if (data.url) {
    res.redirect(data.url);
  } else {
    res.status(500).json({ error: 'No redirect URL returned' });
  }
}
