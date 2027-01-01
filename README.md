# ImageDeck

Android 8.0 以降と最新の Android System WebView を対象にしたアプリランチャー。端末版の初期状態は空です。

1. 「新規デッキ」で名前を入力し、プリセット、写真・画像、アプリアイコンから表紙を選びます。
2. 「アプリを選択」で複数選び「完了」。↑で上位に移動して保存します。
3. 表紙をタップして登録アプリを起動。右上でリストとタイルを切り替えます。
4. 「…」から編集、削除、ホーム画面への固定ができます。複数マスはホームのウィジェット一覧から ImageDeck を追加してデッキを選択します。

## ビルド

JDK 17 と Android SDK Platform 35、Build Tools 35.0.0 を用意し、JAVA_HOME と ANDROID_HOME を設定して bash build.sh を実行します。build/ImageDeck.apk はローカルのテスト鍵で署名されます。公開配布には専用鍵と対象 API の見直しが必要です。再ビルド時の更新には同じ鍵が必要です。

## ブラウザで確認

このディレクトリで python -m http.server 8777 --bind 127.0.0.1 を実行し http://127.0.0.1:8777 を開きます。6件のサンプルを収録。登録対象はデモ用サービスに限られ、起動時はサイトを開きます。データは localStorage に保存します。Python Playwright と /usr/bin/chromium があれば python tests/smoke.py で操作を検証できます。

## 保存と制約

設定からテーマ変更、JSON 保存と復元ができます。JSON には写真やアプリ名も含まれるため取り扱いに注意してください。復元は上書き方式。端末版の読み込みは16 MiBまでです。Android とブラウザでは起動識別子が異なるため同じ環境で復元してください。ホームの配置は復元対象外です。

署名検証、ブラウザの操作テストを実施。Android 実機でのインストール、写真の回転、アプリ起動、再起動時の保持、固定・更新・削除、各ランチャーでのリサイズと直接起動は未検証です。アプリの追加・削除後は ImageDeck を再起動して一覧を読み直してください。

## 素材

写真は Unsplash（assets/photos/sources.txt の各 ID を https://images.unsplash.com/photo- に続けたもの）。Lucide のライセンスは assets/LICENSE。デモのサービスアイコンは各ドメインの favicon を Google S2 経由で取得。各商標は各権利者に帰属します。
