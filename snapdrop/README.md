# 🔗 SnapDrop

**Instant, secure, zero-friction text & file sharing via unique links.**

SnapDrop is a modern alternative to Pastebin and file-sharing utilities, built with a focus on privacy, speed, and beautiful design.

## ✨ Features

- **End-to-End Encrypted**: Content is encrypted in your browser using the Web Crypto API. The server only stores encrypted data and never sees the decryption keys.
- **Zero Friction**: No signup, no installation. Just paste and share.
- **Auto-Expiring**: Content self-destructs after a chosen period (1 hour to 30 days).
- **Burn After Reading**: Option to destroy a snap immediately after it's viewed for the first time.
- **Password Protection**: Add an extra layer of security to sensitive drops.
- **Developer Friendly**: Built-in syntax highlighting for 15+ languages and a `/raw` endpoint for CLI usage.
- **File Sharing**: Drag & drop up to 5 files (25MB total) in a single drop.

## 🛠 Tech Stack

Built for $0/month using generous free tiers:

- **Frontend**: Vanilla HTML/CSS/JS (Zero build step for maximum speed)
- **Editor**: CodeMirror
- **Hosting & API**: Vercel Serverless Functions
- **Database**: Supabase (PostgreSQL)
- **File Storage**: Cloudflare R2 (S3-compatible, zero egress fees)
- **Rate Limiting**: Upstash Redis

## 🚀 Local Development

1. Clone the repository
2. Install dependencies: `npm install`
3. Copy `.env.example` to `.env` and fill in your credentials
4. Run the development server: `npm run dev`

### Required Services Setup

1. **Supabase**: Create a new project and run the schema setup (see `snapdrop_prd.md` for the SQL). Get your URL and Service Role Key.
2. **Cloudflare R2**: Create a bucket named `snapdrop-files`. Get your Account ID, Access Key, and Secret Key.
3. **Upstash Redis**: Create a Redis database and get your REST URL and Token.

## 🔒 Security Model

SnapDrop uses client-side AES-256-GCM encryption.

1. When you create a snap, your browser generates a random key.
2. The content is encrypted using this key *before* it leaves your browser.
3. The server receives and stores the encrypted blob.
4. The key is appended to the shareable URL as a fragment (e.g., `#key123`). URL fragments are *never* sent to the server.
5. When the recipient opens the link, their browser extracts the key from the URL and decrypts the content locally.

This means even if the database is compromised, the data remains secure.

## 📝 License

MIT
