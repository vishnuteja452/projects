export class AppError extends Error {
  constructor(message, statusCode, code) {
    super(message);
    this.statusCode = statusCode;
    this.code = code;
  }
}

export class NotFoundError extends AppError {
  constructor(message = "This snap doesn't exist or has expired.") {
    super(message, 404, 'snap_not_found');
  }
}

export class BurnedError extends AppError {
  constructor() {
    super('This snap has been burned after reading. 🔥', 410, 'snap_burned');
  }
}

export class PasswordRequiredError extends AppError {
  constructor() {
    super('This snap is password-protected.', 401, 'password_required');
  }
}

export class RateLimitError extends AppError {
  constructor(retryAfter = 60) {
    super(`Too many requests. Try again in ${retryAfter} seconds.`, 429, 'rate_limited');
    this.retryAfter = retryAfter;
  }
}

export class ValidationError extends AppError {
  constructor(message) {
    super(message, 400, 'validation_error');
  }
}

export class ContentTooLargeError extends AppError {
  constructor(message = 'Maximum content size is 500KB for text, 25MB for files.') {
    super(message, 413, 'content_too_large');
  }
}

export function handleError(res, error) {
  if (error instanceof AppError) {
    const body = { error: error.code, message: error.message };
    if (error.retryAfter) {
      res.setHeader('Retry-After', error.retryAfter);
      body.retryAfter = error.retryAfter;
    }
    return res.status(error.statusCode).json(body);
  }
  console.error('Unhandled error:', error);
  return res.status(500).json({ error: 'internal_error', message: 'An unexpected error occurred.' });
}
