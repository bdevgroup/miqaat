/**
 * Builds the shared @miqaat/content clients with the mobile-specific adapters.
 *
 * This is the whole point of the mobile <-> content wire-up: the SAME package
 * that the desktop server consumes runs here unchanged, with React Native
 * `fetch` and an in-memory cache injected in place of axios + better-sqlite3.
 * No code in packages/content was modified to make this work.
 */
import { createContentClients, type ContentClients } from '@miqaat/content';

import { createFetchHttpClient } from './httpClient';
import { createMemoryContentCache } from './cache';

let singleton: ContentClients | null = null;

export function getContentClients(): ContentClients {
  if (!singleton) {
    singleton = createContentClients({
      http: createFetchHttpClient(),
      cache: createMemoryContentCache(),
      // Default translation keys (en/fr/ar/ur) are bundled in the package;
      // no override needed here.
    });
  }
  return singleton;
}
