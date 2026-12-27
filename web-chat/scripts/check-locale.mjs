// Render the actual entry screen without connecting to a phone or supplying a token.
import assert from 'node:assert/strict';
import { fileURLToPath } from 'node:url';
import { createElement } from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

for (const language of ['ru', 'ru-RU', 'zh-CN', 'en-US']) {
  Object.defineProperty(globalThis, 'navigator', { configurable: true, value: { language } });
  const server = await createServer({
    root: fileURLToPath(new URL('../', import.meta.url)),
    configFile: false,
    esbuild: { jsx: 'automatic' },
    server: { middlewareMode: true, hmr: false, watch: null },
    optimizeDeps: { noDiscovery: true }
  });
  try {
    const { AIChatScreen } = await server.ssrLoadModule('/src/ui/features/chat/screens/AIChatScreen.tsx');
    const html = renderToStaticMarkup(createElement(AIChatScreen));
    assert.match(html, /type="password"/);
    if (language.startsWith('ru')) {
      assert.match(html, /Подключиться к чату/);
      assert.match(html, /История чатов/);
      assert.doesNotMatch(html, /\p{Script=Han}/u);
    } else {
      assert.match(html, /连接网页聊天/);
      assert.match(html, /对话历史/);
    }
    console.log(language, 'OK');
  } finally {
    await server.close();
  }
}
