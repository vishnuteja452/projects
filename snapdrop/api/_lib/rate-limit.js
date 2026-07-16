import { getRedis } from './redis.js';
import { RateLimitError } from './errors.js';

export async function checkRateLimit(req, action = 'create') {
  const limits = {
    create: { max: 30, windowSecs: 3600 },
    read: { max: 100, windowSecs: 3600 },
  };
  
  const { max, windowSecs } = limits[action] || limits.create;
  const ip = req.headers['x-forwarded-for']?.split(',')[0]?.trim() || 
             req.headers['x-real-ip'] || 
             'unknown';
  const key = `rl:${action}:${ip}`;
  
  try {
    const redis = getRedis();
    if(!redis) return; // fail open
    const current = await redis.incr(key);
    if (current === 1) {
      await redis.expire(key, windowSecs);
    }
    if (current > max) {
      const ttl = await redis.ttl(key);
      throw new RateLimitError(ttl > 0 ? ttl : windowSecs);
    }
  } catch (error) {
    if (error instanceof RateLimitError) throw error;
    console.warn('Rate limit check failed, allowing request:', error.message);
  }
}
