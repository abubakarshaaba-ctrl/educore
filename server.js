import 'dotenv/config';
import express from 'express';
import cookieParser from 'cookie-parser';
import path from 'path';
import { fileURLToPath } from 'url';
import { attachUser } from './src/auth.js';
import { reconcilePendingFeePayments, reconcilePendingSubscriptions } from './src/payments.js';
import pageRoutes from './src/routes/pages.js';
import apiRoutes from './src/routes/api.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();
const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

app.set('view engine', 'ejs');
app.set('views', path.join(__dirname, 'views'));
app.set('trust proxy', 1);

app.use(express.urlencoded({ extended: true }));
app.use(express.json({
  limit: '1mb',
  verify: (req, res, buf) => {
    req.rawBody = buf.toString('utf8');
  },
}));
app.use(cookieParser());

// Serve preserved EduCore brand assets, Alpha37 assets, and PWA files
app.use('/brand', express.static(path.join(__dirname, 'public', 'brand')));
app.use('/assets', express.static(path.join(__dirname, 'public', 'assets')));
app.use('/images', express.static(path.join(__dirname, 'public', 'images')));
app.use('/icons', express.static(path.join(__dirname, 'public', 'icons')));
app.use('/pwa', express.static(path.join(__dirname, 'public', 'pwa')));
app.use('/alpha37', express.static(path.join(__dirname, 'public', 'alpha37'), { redirect: false }));

app.get('/manifest.webmanifest', (req, res) => {
  res.type('application/manifest+json');
  res.sendFile(path.join(__dirname, 'public', 'manifest.webmanifest'));
});

app.get('/sw.js', (req, res) => {
  res.setHeader('Service-Worker-Allowed', '/');
  res.setHeader('Cache-Control', 'no-cache');
  res.type('application/javascript');
  res.sendFile(path.join(__dirname, 'public', 'sw.js'));
});

app.use(attachUser);

app.use('/api', apiRoutes);
app.use('/', pageRoutes);

app.use((req, res) => {
  res.status(404).render('legal', {
    title: 'Page Not Found — EduCoreNG',
    heading: 'Page Not Found',
    updated: 'Error 404',
    sections: [
      {
        title: `No route matched ${req.path}`,
        body: 'Return to the EduCoreNG homepage or sign in to access the school ERP workspace.',
      },
    ],
  });
});

app.use((err, req, res, next) => {
  console.error('[EduCoreNG Error]', err);
  if (req.path.startsWith('/api')) {
    return res.status(500).json({ error: 'Internal server error' });
  }
  return res.status(500).send('Internal server error');
});

app.listen(PORT, HOST, () => {
  console.log(`EduCoreNG running on http://${HOST}:${PORT}`);
  const timer = setInterval(() => {
    try {
      reconcilePendingFeePayments();
      reconcilePendingSubscriptions();
    } catch (err) {
      console.error('[EduCoreNG Reconciler Error]', err);
    }
  }, 60_000);
  if (typeof timer.unref === 'function') timer.unref();
});
