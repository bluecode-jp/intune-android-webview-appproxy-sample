/**
 * Android認証機能のラッパー
 */

(function () {
  /**
   * 二重実行を防止
   */
  if (window.AndroidAuth) {
    return;
  }

  /**
   * Android側の関数群
   */
  const bridge = window.AndroidAuthBridge;

  /**
   * Android側の関数を呼び出したコールバックを保持
   */
  const bridgeCallbacks = new Map();

  /**
   * コールバックの戻り値を受け取る
   */
  const __resolveCallback = (callbackId, returnValue) => {
    const callback = bridgeCallbacks.get(callbackId);
    if (!callback) {
      return;
    }

    bridgeCallbacks.delete(callbackId);

    callback.resolve(returnValue ?? undefined);
  };

  /**
   * サインイン
   */
  const signIn = (scope) => {
    return new Promise((resolve, reject) => {
      try {
        const callbackId = `signIn:${crypto.randomUUID()}`;
        bridgeCallbacks.set(callbackId, { resolve, reject });

        bridge.signIn(scope, callbackId);
      } catch (e) {
        reject(e);
      }
    });
  };

  /**
   * アクセストークンを取得
   */
  const acquireToken = (scope) => {
    return new Promise((resolve, reject) => {
      try {
        const callbackId = `acquireToken:${crypto.randomUUID()}`;
        bridgeCallbacks.set(callbackId, { resolve, reject });

        bridge.acquireToken(scope, callbackId);
      } catch (e) {
        reject(e);
      }
    });
  };

  /**
   * ユーザー名を取得
   */
  const getUsername = () => {
    return new Promise((resolve, reject) => {
      try {
        const callbackId = `getUsername:${crypto.randomUUID()}`;
        bridgeCallbacks.set(callbackId, { resolve, reject });

        bridge.getUsername(callbackId);
      } catch (e) {
        reject(e);
      }
    });
  };

  /**
   * サインアウト
   */
  const signOut = () => {
    return new Promise((resolve, reject) => {
      try {
        const callbackId = `signOut:${crypto.randomUUID()}`;
        bridgeCallbacks.set(callbackId, { resolve, reject });

        bridge.signOut(callbackId);
      } catch (e) {
        reject(e);
      }
    });
  };

  /**
   * 認証機能を提供
   */
  window.AndroidAuth = {
    __resolveCallback,
    signIn,
    acquireToken,
    getUsername,
    signOut,
  };
})();
