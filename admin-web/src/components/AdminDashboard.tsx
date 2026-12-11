"use client";

import React, { useEffect, useState } from "react";
import { User, onAuthStateChanged, signInWithPopup, signOut } from "firebase/auth";
import {
  AlertTriangle,
  CheckCircle2,
  Cloud,
  Database,
  KeyRound,
  LogIn,
  LogOut,
  Megaphone,
  MessageSquareCode,
  RefreshCw,
  RotateCcw,
  Save,
  ShieldAlert,
  ShieldCheck,
  Smartphone,
} from "lucide-react";
import {
  ADMIN_EMAIL,
  FIRESTORE_DATABASE_ID,
  PROJECT_ID,
  auth,
  db,
  googleProvider,
  isFirebaseConfigured,
} from "@/lib/firebase";
import {
  DEFAULT_REMOTE_CONFIG,
  RemoteAppConfig,
  saveRemoteConfig,
  subscribeRemoteConfig,
  validateRemoteConfig,
} from "@/lib/remoteConfig";

interface ToggleRowProps {
  label: string;
  description: string;
  checked: boolean;
  onChange: (next: boolean) => void;
}

function ToggleRow({ label, description, checked, onChange }: ToggleRowProps) {
  return (
    <div className="flex items-center justify-between gap-4 rounded-xl border border-slate-200/80 bg-slate-50/70 p-3.5 dark:border-slate-800 dark:bg-slate-900/50">
      <div className="min-w-0 flex-1">
        <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">
          {label}
        </p>
        <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
          {description}
        </p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-colors ${
          checked ? "bg-emerald-600" : "bg-slate-300 dark:bg-slate-700"
        }`}
      >
        <span
          className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition-transform ${
            checked ? "-translate-x-6" : "-translate-x-1"
          }`}
        />
      </button>
    </div>
  );
}

export default function AdminDashboard() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authBusy, setAuthBusy] = useState(false);

  const [config, setConfig] = useState<RemoteAppConfig>(DEFAULT_REMOTE_CONFIG);
  const [remoteExists, setRemoteExists] = useState<boolean | null>(null);
  const [dirty, setDirty] = useState(false);
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState<{
    type: "success" | "error";
    text: string;
  } | null>(null);

  useEffect(() => {
    if (!auth) {
      setAuthReady(true);
      return;
    }
    return onAuthStateChanged(auth, (currentUser) => {
      setUser(currentUser);
      setAuthReady(true);
    });
  }, []);

  const isAuthorizedAdmin =
    Boolean(user?.emailVerified) &&
    user?.email?.toLowerCase() === ADMIN_EMAIL.toLowerCase();

  useEffect(() => {
    if (!db || !isAuthorizedAdmin) return;
    return subscribeRemoteConfig(
      db,
      (latest, exists) => {
        setRemoteExists(exists);
        if (!dirty) {
          setConfig(latest);
        }
      },
      (err) => {
        setStatusMsg({
          type: "error",
          text: `خطا در همگام‌سازی زنده Firestore: ${err.message}`,
        });
      }
    );
  }, [isAuthorizedAdmin, dirty]);

  async function handleGoogleLogin() {
    if (!auth) return;
    setAuthBusy(true);
    setStatusMsg(null);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      setStatusMsg({
        type: "error",
        text:
          err instanceof Error
            ? `ورود با گوگل ناموفق بود: ${err.message}`
            : "ورود با گوگل ناموفق بود.",
      });
    } finally {
      setAuthBusy(false);
    }
  }

  async function handleLogout() {
    if (!auth) return;
    setAuthBusy(true);
    try {
      await signOut(auth);
      setDirty(false);
      setStatusMsg(null);
    } finally {
      setAuthBusy(false);
    }
  }

  function updateField<K extends keyof RemoteAppConfig>(
    key: K,
    value: RemoteAppConfig[K]
  ) {
    setDirty(true);
    setStatusMsg(null);
    setConfig((prev) => ({ ...prev, [key]: value }));
  }

  async function handleSave() {
    if (!db || !user?.email) return;
    const validationErr = validateRemoteConfig(config);
    if (validationErr) {
      setStatusMsg({ type: "error", text: validationErr });
      return;
    }
    setSaving(true);
    setStatusMsg(null);
    try {
      await saveRemoteConfig(db, config, user.email);
      setDirty(false);
      setStatusMsg({
        type: "success",
        text: "تنظیمات با موفقیت ذخیره شد و هم‌اکنون در اپلیکیشن روزچین اعمال می‌شود.",
      });
    } catch (err) {
      setStatusMsg({
        type: "error",
        text:
          err instanceof Error
            ? `خطا در ذخیره تنظیمات: ${err.message}`
            : "ذخیره تنظیمات با خطا مواجه شد.",
      });
    } finally {
      setSaving(false);
    }
  }

  function handleResetDefaults() {
    setDirty(true);
    setConfig((prev) => ({
      ...DEFAULT_REMOTE_CONFIG,
      updatedBy: prev.updatedBy,
      updatedAt: prev.updatedAt,
    }));
    setStatusMsg(null);
  }

  if (!isFirebaseConfigured) {
    return (
      <main className="mx-auto flex min-h-screen max-w-3xl items-center justify-center p-6">
        <div className="w-full rounded-3xl border border-amber-300/70 bg-white p-8 shadow-sm dark:border-amber-800 dark:bg-slate-900">
          <div className="flex items-center gap-3 text-amber-600 dark:text-amber-400">
            <AlertTriangle className="h-7 w-7 shrink-0" />
            <h1 className="text-xl font-bold">
              تنظیم اتصال Firebase Web App لازم است
            </h1>
          </div>
          <p className="mt-4 text-sm leading-7 text-slate-600 dark:text-slate-300">
            برای فعال‌سازی پنل مدیریت وب روزچین، در کنسول Firebase پروژه{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">
              {PROJECT_ID}
            </code>{" "}
            یک برنامه Web ثبت کنید و مقادیر{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">
              NEXT_PUBLIC_FIREBASE_API_KEY
            </code>{" "}
            و{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">
              NEXT_PUBLIC_FIREBASE_APP_ID
            </code>{" "}
            را در فایل{" "}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">
              admin-web/.env.local
            </code>{" "}
            قرار دهید.
          </p>
          <div className="mt-5 rounded-2xl bg-slate-950 p-4 text-left font-mono text-xs text-emerald-300" dir="ltr">
            <p>cp .env.local.example .env.local</p>
            <p className="mt-1">npm install &amp;&amp; npm run dev</p>
          </div>
        </div>
      </main>
    );
  }

  if (!authReady) {
    return (
      <main className="flex min-h-screen items-center justify-center p-6">
        <div className="flex items-center gap-3 rounded-2xl bg-white px-6 py-4 shadow-sm dark:bg-slate-900">
          <RefreshCw className="h-5 w-5 animate-spin text-emerald-600" />
          <span className="text-sm font-medium">در حال بررسی نشست مدیریت...</span>
        </div>
      </main>
    );
  }

  if (!user) {
    return (
      <main className="mx-auto flex min-h-screen max-w-md items-center justify-center p-6">
        <div className="w-full rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300">
            <ShieldCheck className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-2xl font-extrabold">پنل مدیریت روزچین</h1>
          <p className="mt-2 text-sm leading-6 text-slate-500 dark:text-slate-400">
            کنترل زنده روش‌های ورود، قالب پیامک sms.ir، همگام‌سازی ابری و اطلاعیه‌ها
          </p>

          <button
            type="button"
            onClick={handleGoogleLogin}
            disabled={authBusy}
            className="mt-6 flex w-full items-center justify-center gap-2.5 rounded-2xl bg-emerald-600 px-5 py-3.5 text-sm font-bold text-white transition hover:bg-emerald-700 disabled:opacity-60"
          >
            <LogIn className="h-4 w-4" />
            <span>{authBusy ? "در حال اتصال..." : "ورود با حساب جیمیل مدیر"}</span>
          </button>

          {statusMsg && (
            <p className="mt-4 rounded-xl bg-red-50 p-3 text-xs text-red-700 dark:bg-red-950/60 dark:text-red-300">
              {statusMsg.text}
            </p>
          )}

          <p className="mt-5 text-xs text-slate-400">
            تنها ایمیل تاییدشده <span className="font-mono">{ADMIN_EMAIL}</span> مجاز به ویرایش تنظیمات است.
          </p>
        </div>
      </main>
    );
  }

  if (!isAuthorizedAdmin) {
    return (
      <main className="mx-auto flex min-h-screen max-w-md items-center justify-center p-6">
        <div className="w-full rounded-3xl border border-red-200 bg-white p-8 text-center shadow-sm dark:border-red-900 dark:bg-slate-900">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-red-100 text-red-600 dark:bg-red-950 dark:text-red-400">
            <ShieldAlert className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-xl font-bold">دسترسی غیرمجاز</h1>
          <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
            حساب فعلی شما (<span className="font-mono text-xs">{user.email}</span>) مجوز مدیریت ندارد.
          </p>
          <button
            type="button"
            onClick={handleLogout}
            disabled={authBusy}
            className="mt-6 inline-flex items-center gap-2 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-semibold hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800"
          >
            <LogOut className="h-4 w-4" />
            خروج و انتخاب حساب دیگر
          </button>
        </div>
      </main>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
      {/* Top Bar */}
      <header className="mb-6 flex flex-col justify-between gap-4 rounded-3xl border border-slate-200/80 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 sm:flex-row sm:items-center">
        <div>
          <div className="flex items-center gap-2.5">
            <span className="flex h-10 w-10 items-center justify-center rounded-2xl bg-emerald-600 text-white">
              <ShieldCheck className="h-5 w-5" />
            </span>
            <div>
              <h1 className="text-xl font-extrabold text-slate-900 dark:text-white">
                پنل مدیریت روزچین
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                متصل به Firestore ({FIRESTORE_DATABASE_ID.slice(0, 26)}...) •{" "}
                {remoteExists === false
                  ? "سند اولیه هنوز ذخیره نشده (آماده ایجاد)"
                  : config.updatedAt
                    ? `آخرین بروزرسانی: ${config.updatedAt}`
                    : "همگام‌سازی زنده فعال"}
              </p>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={handleResetDefaults}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            بازنشانی پیش‌فرض
          </button>

          <button
            type="button"
            onClick={handleSave}
            disabled={saving}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white shadow-sm transition hover:bg-emerald-700 disabled:opacity-60"
          >
            <Save className="h-4 w-4" />
            {saving
              ? "در حال ذخیره..."
              : dirty || remoteExists === false
                ? "ذخیره و انتشار تغییرات *"
                : "ذخیره تغییرات"}
          </button>

          <button
            type="button"
            onClick={handleLogout}
            className="inline-flex items-center gap-1.5 rounded-xl bg-slate-100 px-3 py-2 text-xs font-medium text-slate-700 transition hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-200"
          >
            <LogOut className="h-3.5 w-3.5" />
            خروج
          </button>
        </div>
      </header>

      {statusMsg && (
        <div
          className={`mb-6 flex items-center gap-2.5 rounded-2xl border p-4 text-sm font-medium ${
            statusMsg.type === "success"
              ? "border-emerald-200 bg-emerald-50 text-emerald-800 dark:border-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-200"
              : "border-red-200 bg-red-50 text-red-800 dark:border-red-800 dark:bg-red-950/60 dark:text-red-200"
          }`}
        >
          {statusMsg.type === "success" ? (
            <CheckCircle2 className="h-5 w-5 shrink-0" />
          ) : (
            <AlertTriangle className="h-5 w-5 shrink-0" />
          )}
          <span>{statusMsg.text}</span>
        </div>
      )}

      {/* Main Dashboard Grid */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Card 1: Authentication Controls */}
        <section className="rounded-3xl border border-slate-200/80 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-4 flex items-center gap-2.5">
            <KeyRound className="h-5 w-5 text-emerald-600" />
            <h2 className="text-base font-bold">تنظیمات ورود و احراز هویت</h2>
          </div>
          <div className="space-y-3">
            <ToggleRow
              label="ورود و ثبت‌نام با جیمیل (Google Sign-In)"
              description="امکان ورود یک‌کلیکی با Credential Manager و اتصال حساب گوگل در اپ اندروید"
              checked={config.googleSignInEnabled}
              onChange={(v) => updateField("googleSignInEnabled", v)}
            />
            <ToggleRow
              label="ورود با شماره موبایل و کد یکبار مصرف (OTP)"
              description="فعال یا غیرفعال کردن تب ورود با پیامک sms.ir در دیالوگ حساب کاربری"
              checked={config.phoneOtpEnabled}
              onChange={(v) => updateField("phoneOtpEnabled", v)}
            />
          </div>
        </section>

        {/* Card 2: SMS.ir Settings */}
        <section className="rounded-3xl border border-slate-200/80 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-4 flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <MessageSquareCode className="h-5 w-5 text-emerald-600" />
              <h2 className="text-base font-bold">پیکربندی جامع سامانه پیامک sms.ir</h2>
            </div>
            <span
              className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                config.phoneOtpEnabled
                  ? "bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300"
                  : "bg-amber-100 text-amber-700 dark:bg-amber-950 dark:text-amber-300"
              }`}
            >
              {config.phoneOtpEnabled ? "فعال در اپ" : "غیرفعال"}
            </span>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                عنوان قالب (Template Name)
              </label>
              <input
                type="text"
                dir="ltr"
                value={config.smsTemplateName}
                onChange={(e) => updateField("smsTemplateName", e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                کد قالب (Template ID)
              </label>
              <input
                type="number"
                dir="ltr"
                min={1}
                max={99999999}
                value={config.smsTemplateId}
                onChange={(e) =>
                  updateField("smsTemplateId", Number(e.target.value) || 0)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                نام پارامتر کد (Parameter Name)
              </label>
              <input
                type="text"
                dir="ltr"
                value={config.smsOtpParamName}
                onChange={(e) => updateField("smsOtpParamName", e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                تعداد ارقام کد (۴ تا ۸ رقم)
              </label>
              <input
                type="number"
                dir="ltr"
                min={4}
                max={8}
                value={config.smsOtpLength}
                onChange={(e) =>
                  updateField("smsOtpLength", Number(e.target.value) || 6)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                اعتبار کد (ثانیه: ۶۰ تا ۹۰۰)
              </label>
              <input
                type="number"
                dir="ltr"
                min={60}
                max={900}
                value={config.smsOtpExpirySeconds}
                onChange={(e) =>
                  updateField("smsOtpExpirySeconds", Number(e.target.value) || 180)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                تاخیر ارسال مجدد (ثانیه: ۱۵ تا ۳۰۰)
              </label>
              <input
                type="number"
                dir="ltr"
                min={15}
                max={300}
                value={config.smsResendCooldownSeconds}
                onChange={(e) =>
                  updateField(
                    "smsResendCooldownSeconds",
                    Number(e.target.value) || 60
                  )
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                حداکثر تلاش مجاز ورود کد (۱ تا ۱۰)
              </label>
              <input
                type="number"
                dir="ltr"
                min={1}
                max={10}
                value={config.smsMaxAttempts}
                onChange={(e) =>
                  updateField("smsMaxAttempts", Number(e.target.value) || 5)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                آدرس وب‌سرویس HTTPS
              </label>
              <input
                type="url"
                dir="ltr"
                value={config.smsGatewayUrl}
                onChange={(e) => updateField("smsGatewayUrl", e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-600 dark:text-slate-300">
                پیام سفارشی هنگام غیرفعال بودن پیامک (اختیاری)
              </label>
              <input
                type="text"
                maxLength={300}
                placeholder="مثال: ورود با پیامک موقتاً غیرفعال است؛ از جیمیل استفاده کنید."
                value={config.smsDisabledMessage}
                onChange={(e) =>
                  updateField("smsDisabledMessage", e.target.value)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
          </div>

          <p className="mt-4 rounded-xl bg-emerald-50/80 p-3 text-xs leading-5 text-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-300">
            همه تغییرات فوق بلافاصله و به‌صورت آنلاین در اپلیکیشن اندروید اعمال می‌شوند. کلید محرمانه{" "}
            <code className="font-mono">SMS_IR_API_KEY</code> برای امنیت در بخش Secrets اندروید باقی می‌ماند.
          </p>
        </section>

        {/* Card 3: Cloud Sync, Google Drive & Version */}
        <section className="rounded-3xl border border-slate-200/80 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-4 flex items-center gap-2.5">
            <Cloud className="h-5 w-5 text-emerald-600" />
            <h2 className="text-base font-bold">همگام‌سازی ابری و گوگل درایو</h2>
          </div>

          <div className="space-y-3">
            <ToggleRow
              label="همگام‌سازی زنده Firestore"
              description="اجازه ذخیره و بازیابی کارها و اهداف کاربر در پایگاه داده ابری"
              checked={config.cloudSyncEnabled}
              onChange={(v) => updateField("cloudSyncEnabled", v)}
            />
            <ToggleRow
              label="پشتیبان‌گیری رمزگذاری‌شده در Google Drive"
              description="امکان آپلود و بازیابی فایل .rbackup از حساب Google Drive کاربر"
              checked={config.driveBackupEnabled}
              onChange={(v) => updateField("driveBackupEnabled", v)}
            />

            <div className="pt-1">
              <label className="mb-1.5 flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300">
                <Smartphone className="h-4 w-4 text-slate-400" />
                حداقل کد نسخه اندروید (minVersionCode)
              </label>
              <input
                type="number"
                dir="ltr"
                min={1}
                max={999999}
                value={config.minVersionCode}
                onChange={(e) =>
                  updateField("minVersionCode", Number(e.target.value) || 1)
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
          </div>
        </section>

        {/* Card 4: Maintenance & Live Announcement */}
        <section className="rounded-3xl border border-slate-200/80 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-4 flex items-center gap-2.5">
            <Megaphone className="h-5 w-5 text-emerald-600" />
            <h2 className="text-base font-bold">اطلاعیه زنده و وضعیت نگهداری</h2>
          </div>

          <div className="space-y-4">
            <ToggleRow
              label="حالت نگهداری سرویس‌های ابری (Maintenance Mode)"
              description="نمایش بنر هشدار ثابت در صفحه اصلی اپ هنگام بروزرسانی سرورها (بخش آفلاین همیشه فعال می‌ماند)"
              checked={config.maintenanceMode}
              onChange={(v) => updateField("maintenanceMode", v)}
            />

            <div>
              <div className="mb-1.5 flex items-center justify-between text-xs">
                <span className="font-semibold text-slate-600 dark:text-slate-300">
                  متن بنر اطلاعیه در صفحه امروز اپ
                </span>
                <span className="text-slate-400">
                  {config.announcementText.trim().length} / 500
                </span>
              </div>
              <textarea
                rows={3}
                maxLength={500}
                placeholder="مثال: نسخه ۱.۲.۰ با تقویم شمسی و رمزگذاری گوگل درایو منتشر شد..."
                value={config.announcementText}
                onChange={(e) => updateField("announcementText", e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm outline-none focus:border-emerald-500 dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
          </div>
        </section>
      </div>

      {/* Live Payload Preview */}
      <section className="mt-6 rounded-3xl border border-slate-200/80 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="mb-3 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Database className="h-4 w-4 text-emerald-600" />
            <h3 className="text-sm font-bold">پیش‌نمایش سند Firestore (/app_config/settings)</h3>
          </div>
          <span className="font-mono text-xs text-slate-400" dir="ltr">
            {PROJECT_ID}
          </span>
        </div>
        <pre
          dir="ltr"
          className="overflow-x-auto rounded-2xl bg-slate-950 p-4 text-xs leading-6 text-emerald-300"
        >
          {JSON.stringify(
            {
              ...config,
              updatedBy: user.email,
            },
            null,
            2
          )}
        </pre>
      </section>
    </div>
  );
}
