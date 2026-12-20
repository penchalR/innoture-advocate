// @ts-check
const expoFlat = require('eslint-config-expo/flat');

module.exports = [
  ...expoFlat,
  {
    ignores: ['.expo/**', 'node_modules/**', 'dist/**', 'web-build/**', 'expo-env.d.ts'],
  },
];
