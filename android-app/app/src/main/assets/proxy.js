(function () {
  /**
   * 二重実行を防止
   */
  if (window.AndroidProxy) {
    return;
  }

  /**
   * ProxyJsBridgeが提供する関数群を取得
   */
  const bridge = window.AndroidProxyBridge;

  /**
   * ProxyJsBridgeの関数を呼び出したコールバックを保持
   */
  const bridgeCallbacks = new Map();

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
   * AppProxyのURLか判定
   */
  const __isProxyOrigin = (url) => {
    try {
      const urlObj = new URL(url, window.location.href);
      const proxyObj = new URL(bridge.getProxyOrigin());

      return urlObj.origin === proxyObj.origin;
    } catch (error) {
      return false;
    }
  };

  /**
   * 書き換え済みマークのヘッダー
   * - webView.shouldInterceptRequestとの重複実行を回避
   */
  const tokenAddedHeaderKey = "x-proxy-token-added";

  /*
   * fetch関数を改造
   */

  const originalFetch = window.fetch;
  window.fetch = async function (url, options) {
    const newOptions = options ?? {};

    let token = undefined;
    if (__isProxyOrigin(url)) {
      token = await acquireToken(bridge.getProxyScope());
    }

    if (token) {
      const newHeaders = new Headers(newOptions.headers);
      newHeaders.set("Authorization", `Bearer ${token}`);
      newHeaders.set(tokenAddedHeaderKey, "true");
      newOptions.headers = newHeaders;
    }

    return originalFetch(url, newOptions);
  };

  /*
   * XMLHttpRequest.send関数を改造
   */

  const originalOpen = XMLHttpRequest.prototype.open;
  const originalSend = XMLHttpRequest.prototype.send;

  XMLHttpRequest.prototype.open = function (
    method,
    url,
    async,
    user,
    password,
  ) {
    this._requestInfo = { method, url };
    return originalOpen.call(this, method, url, async, user, password);
  };

  XMLHttpRequest.prototype.send = function (data) {
    let token = undefined;
    if (__isProxyOrigin(url)) {
      token = bridge.acquireTokenBlocking(bridge.getProxyScope());
    }

    if (token) {
      this.setRequestHeader("Authorization", `Bearer ${token}`);
      this.setRequestHeader(tokenAddedHeaderKey, "true");
    }

    return originalSend.call(this, data);
  };

  /**
   * 認証機能を提供
   */
  window.AndroidProxy = {
    acquireToken,
    getUsername,
    signOut,
    __resolveCallback,
  };
})();
