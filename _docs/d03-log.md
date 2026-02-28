<!-- omit in toc -->
# ログ機能を実装

- [概要](#概要)

## 概要

ログ機能について、`Log.d`関数などを直接使うのではなく、DIを使って疎結合にしています。

関係するソースコードは以下の通りです。

- log
  - AppLogger.kt
    - ログ機能のインターフェース
  - LogcatLogger.kt
    - Logcat（`Log.d`関数など）を使ってログ機能を実装したクラス
  - LogExtensions.kt
    - ログ関連の拡張関数群

LogcatLoggerを改変すると、ログ出力の仕様を一括で変更できます。

またLogcatLogger以外のログ機能実装クラスを作成することも可能です。
