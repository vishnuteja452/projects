import cookie from 'cookie';

export default async function handler(req, res) {
  // Clear cookies
  const clearAuth = cookie.serialize('sb-access-token', '', {
    httpOnly: true,
    secure: process.env.NODE_ENV !== 'development',
    sameSite: 'lax',
    path: '/',
    expires: new Date(0)
  });
  
  const clearRefresh = cookie.serialize('sb-refresh-token', '', {
    httpOnly: true,
    secure: process.env.NODE_ENV !== 'development',
    sameSite: 'lax',
    path: '/',
    expires: new Date(0)
  });

  res.setHeader('Set-Cookie', [clearAuth, clearRefresh]);
  res.redirect('/');
}
