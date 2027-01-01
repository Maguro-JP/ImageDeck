# 構成と画面遷移

一覧 → 新規・編集 → 表紙／アプリ選択 → 保存 → 一覧  
一覧／ホームの表紙 → 詳細 → 外部アプリ  
ホームのウィジェット選択 → Configure → Deck 選択 → Widget 描画

src/core/models.js が Deck、AppEntry、表紙設定を管理。Deck.id と AppEntry.deckId で関連付け、配列順を保存します。画像はプリセットのパス、Activity 識別子、縮小した画像の data URL のいずれかです。src/features/ui.js が一覧・編集・詳細・設定を描画します。

src/app/Main.java がローカル WebView と Android API の橋渡しを担当します。外部ページへの遷移と通信を停止し、起動先は MAIN / LAUNCHER の公開 Activity に限定します。写真はシステムのファイル選択経由で読み込みます。src/core/Store.java がアプリ専用領域の AtomicFile に JSON を保存し、ウィジェットとショートカットも同じデータを参照します。

src/widget/Configure.java がウィジェット ID と Deck ID の対応を SharedPreferences に保存します。Widget.java がサイズ変更時と保存時に WidgetConfig を再計算します。削除したデッキの固定ショートカットは無効化し、ウィジェットは一覧へのリンクに戻します。
