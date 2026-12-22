import { spawn, spawnSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { createServer } from 'node:net';
import { resolve } from 'node:path';
import { emitKeypressEvents } from 'node:readline';
import { fileURLToPath } from 'node:url';

const mode = process.argv[2];
if (mode !== 'ui' && mode !== 'full') throw new Error('Expected dev:ui or dev:full.');

const frontendDir = fileURLToPath(new URL('..', import.meta.url));
const backendDir = resolve(frontendDir, '..', 'social-spark');
const next = resolve(frontendDir, 'node_modules', 'next', 'dist', 'bin', 'next');
const windows = process.platform === 'win32';
const uiOnly = mode === 'ui';
const children = [];
let stopping = false;
let keyboardListener;

if (!existsSync(next)) {
  console.error('Run npm ci in socialspark-frontend first.');
  process.exit(1);
}

// Fail early instead of adopting a server that belongs to another terminal.
async function requireFreePort(port) {
  await new Promise((resolve, reject) => {
    const probe = createServer();
    probe.once('error', () => reject(new Error('Port ' + port + ' is already in use. Stop the existing server and retry.')));
    probe.listen(port, '127.0.0.1', () => probe.close(resolve));
  });
}

function shutdown(code) {
  if (stopping) return;
  stopping = true;
  console.log('\nStopping SocialSpark development servers…');
  if (keyboardListener) {
    process.stdin.off('keypress', keyboardListener);
    process.stdin.setRawMode(false);
    process.stdin.pause();
  }

  if (windows) {
    for (const pid of children) {
      const taskkill = resolve(process.env.SystemRoot ?? 'C:\\Windows', 'System32', 'taskkill.exe');
      spawnSync(taskkill, ['/pid', String(pid), '/t', '/f'], { stdio: 'ignore', windowsHide: true });
    }
    process.exit(code);
  }

  const signalChildren = signal => {
    for (const pid of children) {
      try { process.kill(-pid, signal); }
      catch (error) { if (error.code !== 'ESRCH') console.error('Could not stop child process ' + pid + '.'); }
    }
  };
  signalChildren('SIGTERM');
  setTimeout(() => {
    signalChildren('SIGKILL');
    process.exit(code);
  }, 1500);
}

function start(label, command, args, cwd, env) {
  const child = spawn(command, args, {
    cwd, env, detached: true, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'],
  });
  child.stdout.pipe(process.stdout, { end: false });
  child.stderr.pipe(process.stderr, { end: false });
  if (child.pid) children.push(child.pid);
  child.once('error', error => {
    console.error(label + ' could not start: ' + error.message);
    shutdown(1);
  });
  child.once('exit', code => {
    if (!stopping) {
      console.error(label + ' exited. Stopping the development session.');
      shutdown(code ?? 1);
    }
  });
}

try {
  await requireFreePort(3000);
  if (!uiOnly) await requireFreePort(8080);
} catch (error) {
  console.error(error.message);
  process.exit(1);
}

process.once('SIGINT', () => shutdown(130));
process.once('SIGTERM', () => shutdown(143));
if (windows) process.once('SIGBREAK', () => shutdown(130));

// On Windows, keep Ctrl+C in this runner so cmd and Java are stopped together.
if (windows && process.stdin.isTTY) {
  emitKeypressEvents(process.stdin);
  process.stdin.setRawMode(true);
  keyboardListener = (_, key) => { if (key?.ctrl && key.name === 'c') shutdown(130); };
  process.stdin.on('keypress', keyboardListener);
}

if (!uiOnly) {
  const backendEnv = { ...process.env, SPRING_PROFILES_ACTIVE: 'dev', SERVER_PORT: '8080' };
  // An omitted Groq key allows text-only development without contacting Groq.
  const mavenArgs = ['org.springframework.boot:spring-boot-maven-plugin:run', '-Dspring-boot.run.profiles=dev'];
  if (!backendEnv.GROQ_API_KEY && !backendEnv.SOCIALSPARK_GROQ_API_KEY) {
    mavenArgs.push('-Dspring-boot.run.arguments=--socialspark.groq.api-key=');
  }
  if (windows) {
    start('Spring Boot', process.env.ComSpec ?? 'cmd.exe',
      ['/d', '/c', 'mvnw.cmd', ...mavenArgs], backendDir, backendEnv);
  } else {
    start('Spring Boot', 'sh', ['./mvnw', ...mavenArgs], backendDir, backendEnv);
  }
}

const frontendEnv = {
  ...process.env,
  NODE_ENV: 'development',
  NEXT_PUBLIC_SOCIALSPARK_TEST_DATA: uiOnly ? '1' : '0',
  SOCIALSPARK_TEST_DATA: uiOnly ? '1' : '0',
  NEXT_PUBLIC_API_URL: 'http://localhost:8080',
};
console.log(uiOnly ? 'Test data only. Open http://localhost:3000/dashboard, /journal, or /ideas.'
  : 'Full development. Open http://localhost:3000. Ctrl+C stops both servers.');
start('Next.js', process.execPath, [next, 'dev', '--hostname', 'localhost', '--port', '3000'], frontendDir, frontendEnv);
