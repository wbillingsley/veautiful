// The entry point (the linked Scala.js output) is passed in by build.sbt, so it follows Scala version changes
const path = require('path');
const { env } = require('process');

module.exports = (env) => {
  return {
    mode: env.mode,
    entry: env.entry,
    // sbt 2 puts the linked JS under the root target/out/..., outside docs/, so its imports can't find
    // docs/node_modules by searching upwards. Tell webpack where they are.
    resolve: {
      modules: [path.resolve(__dirname, 'node_modules'), 'node_modules'],
      // The logo lives in the top-level branding/ directory (not MIT licensed; see LICENSE and TRADEMARKS.md).
      alias: {
        'veautiful-branding': path.resolve(__dirname, '../branding'),
      },
    },
    module: {
      rules: [
        // Bundle SVGs into packed.js as data URLs, so the deployed site needs no separate image files
        { test: /\.svg$/, type: 'asset/inline' },
      ],
    },
    output: {
      filename: 'packed.js',
      path: path.resolve(__dirname, 'packed'),
    },
  };
}