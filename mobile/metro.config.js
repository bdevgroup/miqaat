// Metro config for the Miqāt mobile app.
//
// The mobile app is intentionally OUTSIDE the desktop npm workspaces (so the
// Metro bundler and the desktop Vite/Electron toolchains never fight over one
// node_modules tree). But it still needs to consume the shared, platform
// agnostic `@miqaat/content` package, whose source lives one level up at
// ../packages/content. Two things make that work:
//
//   1. watchFolders — let Metro reach and watch files outside mobile/.
//   2. extraNodeModules — resolve the bare import `@miqaat/content` to the
//      package's TypeScript SOURCE (src/), so Metro transpiles it directly and
//      we do not have to build the package to a dist/ first. The package has
//      zero platform imports, so its source runs unchanged under React Native.
//
// The matching TypeScript path mapping lives in tsconfig.json so `tsc` and the
// editor resolve the same way. See README.md "Wiring in @miqaat/content".

const { getDefaultConfig } = require('expo/metro-config');
const path = require('path');

const projectRoot = __dirname;
const contentPkgRoot = path.resolve(projectRoot, '..', 'packages', 'content');

const config = getDefaultConfig(projectRoot);

// 1. Watch the shared package source so changes trigger a rebuild.
config.watchFolders = [contentPkgRoot];

// 2. Resolve `@miqaat/content` to its source entry, and still resolve this
//    app's own dependencies from mobile/node_modules.
config.resolver.extraNodeModules = {
  '@miqaat/content': path.resolve(contentPkgRoot, 'src'),
};
config.resolver.nodeModulesPaths = [path.resolve(projectRoot, 'node_modules')];

module.exports = config;
