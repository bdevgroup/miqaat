/**
 * Flush cache rows for methods 7, 8, 12.
 * Old rows were computed with wrong method parameters (see adhan-compute.ts).
 * Offline users never get the Aladhan refresh, so the 24 h TTL is not enough.
 */
export const migration016FlushFixedMethodCache = {
  version: 16,
  up(db: any) {
    db.prepare('DELETE FROM prayer_times_cache WHERE method IN (7, 8, 12)').run();
  },
};
