import { Redis } from '@upstash/redis';

let client = null;

export function getRedis() {
  if (!client) {
    if(!process.env.UPSTASH_REDIS_REST_URL) return null;
    client = new Redis({
      url: process.env.UPSTASH_REDIS_REST_URL,
      token: process.env.UPSTASH_REDIS_REST_TOKEN,
    });
  }
  return client;
}
