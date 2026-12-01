# Sigit Cloud Bot v7.0

WhatsApp Bot multi-fungsi berbasis [Baileys](https://github.com/WhiskeySockets/Baileys) (Node.js). Dilengkapi fitur downloader TikTok/TikWM, Stecu VN, pengelolaan grup, dan saluran official.

## Fitur utama

- Koneksi WhatsApp multi-device via pairing code (state tetap disimpan, tidak perlu scan ulang berkali-kali)
- Downloader TikTok (TikWM) & Stecu VN
- Menu interaktif untuk pengguna
- Pengelolaan grup: join, leave, kick
- Saluran/channel official terintegrasi
- Auto-reconnect saat putus koneksi

## Struktur project

```
bot/
├── index.js          # Entry point bot
├── package.json
├── config.js         # Konfigurasi channel (URL, nama, JID)
├── jadwalsholat.js   # Jadwal sholat
├── menu.js           # Handler menu
├── join.js           # Handler join grup
├── leave.js          # Handler leave grup
├── kick.js           # Handler kick anggota
├── tiktok.js         # Downloader TikTok
├── swgc.js           # Stecu VN
├── saluran.js        # Handler saluran
├── brat.js           # Handler tambahan
├── contacts.vcf
├── session_auth/     # Session autentikasi WhatsApp (jangan dibagikan)
└── tmp_tt/           # File sementara
```

## Instalasi

1. Clone atau pindahkan folder `bot/` ini ke working directory.
2. Install dependensi:

```bash
cd /data/home/bot
npm install
```

3. Pastikan file `.env` sudah tersedia di root project (Anda sudah punya akses `.env` GitHub, silakan ambil dari sana. Jangan meminta token ke saya).

Contoh format `.env` (isi nilai sesuai milik Anda, jangan commit file asli):

```env
# Contoh saja — isi dengan nilai asli Anda dari .env GitHub
BOT_NAME=Sigit Cloud Bot v7.0
OWNER_NUMBER=628xxxxxxxxxx
CHANNEL_URL=https://whatsapp.com/channel/0029VbBZ9AmJ3jupObG7To0m
CHANNEL_NAME=Saluran Official
CHANNEL_JID=120363406673016975@newsletter
```

4. Jalankan bot:

```bash
npm start
```

Atau langsung dengan node:

```bash
node index.js
```

## Penggunaan

- Saat pertama kali dijalankan, bot akan meminta kode pairing WhatsApp. Masukkan kode di WhatsApp > Perangkat Tertaut > Tangkap perangkat.
- Session disimpan di `session_auth/` agar tidak perlu pairing ulang setiap restart.
- Ketik perintah menu sesuai yang ada di `menu.js` untuk melihat daftar fitur.

## Catatan kendala terbaru

Berdasarkan catatan terakhir, bot sedang mengalami WhatsApp disconnect code **405**. Jika hal itu terjadi, periksa:
- Koneksi internet host/VPS
- Status nomor WhatsApp yang dipasangkan (belum dibanned/limit)
- Sesi di `session_auth/` mungkin perlu di-refresh (hapus folder `session_auth/` lalu scan ulang pairing)

## Lisensi

ISC

---

Dibuat untuk Sigit Cloud Bot v7.0. Jangan membagikan `session_auth/` dan `.env` kepada siapa pun.