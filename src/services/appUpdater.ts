export interface AppUpdateInfo {
  versionName: string;
  tagName: string;
  releaseNotes: string;
  apkDownloadUrl: string;
  apkFileName: string;
  apkSizeBytes: number;
  publishedAt: string;
  htmlUrl: string;
  sha256SumsUrl?: string;
}

export type UpdateCheckResult =
  | { status: 'update-available'; info: AppUpdateInfo }
  | { status: 'up-to-date'; currentVersion: string }
  | { status: 'not-configured' }
  | { status: 'error'; message: string };

const REPO_KEY = 'cd_github_update_repo';
const AUTO_CHECK_KEY = 'cd_auto_check_updates';
const LAST_CHECK_KEY = 'cd_last_update_check';
const REPO_REGEX = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/;

export const CURRENT_APP_VERSION = '1.0.0';
export const DEFAULT_GITHUB_REPO = 'amit503591-ui/clearance-deals';
export const AUTO_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000;

export function isValidGithubRepo(repo: string): boolean {
  return REPO_REGEX.test(repo.trim());
}

export function isNewerVersion(remote: string, current: string): boolean {
  const toParts = (v: string) =>
    v
      .replace(/^v/i, '')
      .split('-')[0]
      .split('.')
      .map((n) => parseInt(n, 10) || 0);

  const r = toParts(remote);
  const c = toParts(current);
  const len = Math.max(r.length, c.length);
  for (let i = 0; i < len; i++) {
    const rv = r[i] ?? 0;
    const cv = c[i] ?? 0;
    if (rv > cv) return true;
    if (rv < cv) return false;
  }
  return false;
}

function isTrustedGithubUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    const host = parsed.hostname.toLowerCase();
    return (
      parsed.protocol === 'https:' &&
      (host === 'github.com' ||
        host === 'objects.githubusercontent.com' ||
        host.endsWith('.githubusercontent.com'))
    );
  } catch {
    return false;
  }
}

export const appUpdater = {
  getGithubRepo(): string {
    try {
      const saved = localStorage.getItem(REPO_KEY)?.trim();
      if (saved) return saved;
    } catch {}
    return (
      (import.meta.env.VITE_GITHUB_REPO as string | undefined)?.trim() ||
      DEFAULT_GITHUB_REPO
    );
  },

  saveGithubRepo(repo: string) {
    try {
      localStorage.setItem(REPO_KEY, repo.trim());
    } catch {}
  },

  isAutoCheckEnabled(): boolean {
    try {
      const saved = localStorage.getItem(AUTO_CHECK_KEY);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  },

  setAutoCheckEnabled(enabled: boolean) {
    try {
      localStorage.setItem(AUTO_CHECK_KEY, enabled ? 'true' : 'false');
    } catch {}
  },

  getLastCheckMillis(): number {
    try {
      return parseInt(localStorage.getItem(LAST_CHECK_KEY) || '0', 10) || 0;
    } catch {
      return 0;
    }
  },

  saveLastCheckMillis(ts = Date.now()) {
    try {
      localStorage.setItem(LAST_CHECK_KEY, String(ts));
    } catch {}
  },

  async checkForUpdates(
    githubRepo: string,
    currentVersion = CURRENT_APP_VERSION
  ): Promise<UpdateCheckResult> {
    const cleanRepo = githubRepo
      .trim()
      .replace(/^https:\/\/github\.com\//i, '')
      .replace(/\/+$/, '');

    if (!isValidGithubRepo(cleanRepo)) {
      return { status: 'not-configured' };
    }

    try {
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 8000);

      const res = await fetch(
        `https://api.github.com/repos/${cleanRepo}/releases/latest`,
        {
          signal: controller.signal,
          headers: { Accept: 'application/vnd.github+json' },
        }
      );
      clearTimeout(timeout);

      if (res.status === 404) {
        return { status: 'up-to-date', currentVersion };
      }
      if (!res.ok) {
        return { status: 'error', message: `GitHub returned HTTP ${res.status}` };
      }

      const json = await res.json();
      const tagName = String(json.tag_name || '').trim();
      const remoteVersion = tagName.replace(/^v/i, '').trim();

      if (!remoteVersion || !isNewerVersion(remoteVersion, currentVersion)) {
        return { status: 'up-to-date', currentVersion };
      }

      const assets: any[] = Array.isArray(json.assets) ? json.assets : [];
      const apkAssets = assets.filter(
        (a) => typeof a?.name === 'string' && a.name.toLowerCase().endsWith('.apk')
      );

      const bestAsset =
        apkAssets.find((a) => {
          const n = a.name.toLowerCase();
          return n.includes('signed') || n.includes('release');
        }) ||
        apkAssets.find((a) => !a.name.toLowerCase().includes('unsigned')) ||
        apkAssets[0];

      const apkUrl = String(bestAsset?.browser_download_url || '');
      if (!apkUrl || !isTrustedGithubUrl(apkUrl)) {
        return {
          status: 'error',
          message: `No signed APK asset found in release ${tagName}`,
        };
      }

      const shaAsset = assets.find(
        (a) =>
          typeof a?.name === 'string' &&
          a.name.toLowerCase().includes('sha256') &&
          a.name.toLowerCase().endsWith('.txt')
      );
      const rawShaUrl = String(shaAsset?.browser_download_url || '');
      const sha256SumsUrl = rawShaUrl && isTrustedGithubUrl(rawShaUrl) ? rawShaUrl : undefined;

      const releaseNotes = String(json.body || '')
        .replace(/[#*`>]/g, '')
        .trim()
        .slice(0, 320);

      return {
        status: 'update-available',
        info: {
          versionName: remoteVersion,
          tagName,
          releaseNotes:
            releaseNotes || 'Bug fixes, optimizations, and latest improvements.',
          apkDownloadUrl: apkUrl,
          apkFileName: String(bestAsset.name || 'DealsLDTP-release.apk'),
          apkSizeBytes: Number(bestAsset.size || 0),
          publishedAt: String(json.published_at || ''),
          htmlUrl: String(json.html_url || `https://github.com/${cleanRepo}/releases`),
          sha256SumsUrl,
        },
      };
    } catch (err: any) {
      return {
        status: 'error',
        message: err?.name === 'AbortError' ? 'Update check timed out' : 'Unable to reach GitHub releases',
      };
    }
  },
};
