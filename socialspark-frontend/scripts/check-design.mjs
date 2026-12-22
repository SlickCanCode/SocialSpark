import { readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { join, relative } from 'node:path';
import ts from 'typescript';

const root = fileURLToPath(new URL('..', import.meta.url));
const baselinePath = join(root, 'scripts/ui-baseline.json');
const protectedPrimitives = 'components/ui/';
const statusAnimations = new Set(['animate-status-spin']);

function* sourceFiles(directory) {
  for (const entry of readdirSync(directory, { withFileTypes: true })) {
    const path = join(directory, entry.name);
    if (entry.isDirectory()) yield* sourceFiles(path);
    else if (/\.[cm]?[jt]sx?$/.test(entry.name) || entry.name.endsWith('.css')) yield path;
  }
}

function inspect(path) {
  const name = relative(root, path).replaceAll('\\', '/');
  if (name === 'app/globals.css') return [];
  if (name.endsWith('.css')) return [{ key: JSON.stringify([name, 'Use the shared stylesheet and semantic utilities', name]), line: 1 }];
  const source = ts.createSourceFile(name, readFileSync(path, 'utf8'), ts.ScriptTarget.Latest, true,
    name.endsWith('.js') || name.endsWith('.jsx') ? ts.ScriptKind.JSX : ts.ScriptKind.TSX);
  const findings = [];

  function report(node, rule, value) {
    const line = source.getLineAndCharacterOfPosition(node.getStart(source)).line + 1;
    findings.push({ key: JSON.stringify([name, rule, value]), line });
  }

  function visit(node) {
    if ((ts.isJsxOpeningElement(node) || ts.isJsxSelfClosingElement(node))
        && node.tagName.getText(source) === 'button' && !name.startsWith(protectedPrimitives)) {
      report(node, 'Use the shared Button', '<button>');
    }
    if (ts.isStringLiteral(node) || ts.isNoSubstitutionTemplateLiteral(node) || ts.isTemplateLiteralToken(node)) {
      const text = node.text;
      for (const match of text.matchAll(/#[\da-f]{8}\b|#[\da-f]{6}\b|#[\da-f]{4}\b|#[\da-f]{3}\b|\b(?:rgba?|hsla?|oklch)\([^)]*\)/gi)) {
        report(node, 'Use a semantic color token', match[0].toLowerCase());
      }
      for (const match of text.matchAll(/\b(?:bg|text|border|ring|outline|fill|stroke|from|via|to)-(?:red|green|blue|amber|yellow|gray|zinc|slate|neutral|stone|rose|orange|cyan|violet|indigo|sky|teal|emerald|lime|purple|fuchsia|pink)-\d+\b/g)) {
        report(node, 'Use a semantic color token', match[0]);
      }
      for (const match of text.matchAll(/\banimate-(?:\[[^\]]+\]|[\w-]+)/g)) {
        if (!statusAnimations.has(match[0])) report(node, 'Use shared state motion', match[0]);
      }
    }
    ts.forEachChild(node, visit);
  }
  visit(source);
  return findings;
}

const actual = {};
const baseline = JSON.parse(readFileSync(baselinePath, 'utf8'));
let failed = false;
for (const directory of ['app', 'components']) {
  for (const path of sourceFiles(join(root, directory))) {
    for (const { key, line } of inspect(path)) {
      actual[key] = (actual[key] ?? 0) + 1;
      if (actual[key] <= (baseline[key] ?? 0)) continue;
      const [file, rule, value] = JSON.parse(key);
      console.error(file + ':' + line + ' ' + rule + ' (' + value + ')');
      failed = true;
    }
  }
}

if (process.argv.includes('--prune') && !failed) {
  const sorted = Object.fromEntries(Object.entries(actual).sort(([a], [b]) => a.localeCompare(b)));
  writeFileSync(baselinePath, JSON.stringify(sorted, null, 2) + '\n');
}
if (failed) process.exitCode = 1;
else console.log('Design guard passed. Only approved shared styles and existing baseline findings were found.');
