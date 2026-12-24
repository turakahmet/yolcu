package com.islamyolu.app.game;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.text.InputType;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Kelime oyununun harf kutuları. Klavye tek tek kutulara değil bu görünüme bağlıdır: her harfte
 * odak değişmediğinden hızlı yazarken harf kaybolmaz, sorular arasında klavye kapanmaz.
 */
public final class WordBoardView extends LinearLayout {

    interface Listener {
        /** Kullanıcı harf yazdı veya sildi. */
        void onLettersEdited();

        /** Klavyenin onay tuşu. */
        void onSubmit();
    }

    private static final int SCREEN_PADDING_DP = 32;
    private static final int TILE_GAP_DP = 6;
    private static final int TILE_MIN_WIDTH_DP = 36;
    private static final int TILE_MAX_WIDTH_DP = 46;
    private static final int TILE_HEIGHT_DP = 54;

    private final List<LetterTileView> tiles = new ArrayList<>();
    @Nullable
    private Listener listener;
    private boolean numeric;
    /** Yanıt sonuçlandı; kutular değişmez ama klavye açık kalır. */
    private boolean locked = true;
    /** Sıradaki harfin yazılacağı kutu; açık kutu kalmadıysa -1. */
    private int cursor = -1;

    public WordBoardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
    }

    void setListener(@NonNull Listener listener) {
        this.listener = listener;
    }

    // --- Kutular ---

    /** Yeni sorunun boş kutularını kurar. */
    void showWords(@NonNull String[] words, boolean numericAnswer) {
        Configuration config = getResources().getConfiguration();
        float density = getResources().getDisplayMetrics().density;
        int maxDp = Math.round(getResources().getDimension(R.dimen.game_content_max_width) / density);
        int availableDp = Math.min(config.screenWidthDp, maxDp) - SCREEN_PADDING_DP;
        int maxPerRow = Math.max(1, (availableDp + TILE_GAP_DP) / (TILE_MIN_WIDTH_DP + TILE_GAP_DP));
        List<Integer> rows = LetterRows.split(words, maxPerRow);
        int longest = 1;
        for (int row : rows) {
            longest = Math.max(longest, row);
        }
        int tileDp = Math.min(TILE_MAX_WIDTH_DP, (availableDp - TILE_GAP_DP * (longest - 1)) / longest);
        int width = Math.round(tileDp * density);
        int height = Math.round(TILE_HEIGHT_DP * density);
        int gap = Math.round(TILE_GAP_DP * density);

        removeAllViews();
        tiles.clear();
        for (int size : rows) {
            LinearLayout row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER);
            LayoutParams rowParams = new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = getChildCount() == 0 ? 0 : gap * 2;
            for (int i = 0; i < size; i++) {
                LetterTileView tile = new LetterTileView(getContext(), height);
                int index = tiles.size();
                tile.setOnClickListener(v -> onTileTapped(index));
                LayoutParams params = new LayoutParams(width, height);
                params.leftMargin = i == 0 ? 0 : gap;
                row.addView(tile, params);
                tiles.add(tile);
            }
            addView(row, rowParams);
        }
        for (int i = 0; i < tiles.size(); i++) {
            describe(i);
        }
        locked = false;
        moveCursor(tiles.isEmpty() ? -1 : 0);
        requestFocus();
        numeric = numericAnswer;
        // Klavye harf/rakam düzenine geçsin, önceki sorudan öneri taşımasın
        inputManager().restartInput(this);
    }

    @NonNull
    String text() {
        StringBuilder text = new StringBuilder();
        for (LetterTileView tile : tiles) {
            text.append(tile.getText());
        }
        return text.toString();
    }

    boolean isComplete() {
        return !tiles.isEmpty() && text().length() == tiles.size();
    }

    @NonNull
    List<Integer> openTiles() {
        List<Integer> open = new ArrayList<>();
        for (int i = 0; i < tiles.size(); i++) {
            if (tiles.get(i).isOpen()) {
                open.add(i);
            }
        }
        return open;
    }

    /** Doğru yanıt: kutular doğru yazılışla yeşile döner ve kilitlenir. */
    void showCorrect(@NonNull String answer) {
        locked = true;
        for (int i = 0; i < tiles.size(); i++) {
            tiles.get(i).setLetter(String.valueOf(answer.charAt(i)));
            tiles.get(i).setMark(LetterTileView.Mark.CORRECT);
            describe(i);
        }
    }

    void showWrong() {
        for (LetterTileView tile : tiles) {
            if (tile.isOpen()) {
                tile.setMark(LetterTileView.Mark.WRONG);
            }
        }
    }

    void clearWrong() {
        for (LetterTileView tile : tiles) {
            if (tile.mark() == LetterTileView.Mark.WRONG) {
                tile.setMark(LetterTileView.Mark.NONE);
            }
        }
    }

    /** Kutuyu jokere ayırır; harfi {@link #setRevealedLetter} ile yazılır. */
    void reserveForJoker(int index) {
        tiles.get(index).setMark(LetterTileView.Mark.REVEALED);
        if (cursor == index) {
            int next = nextOpen(index);
            moveCursor(next >= 0 ? next : previousOpen(index));
        }
    }

    void setRevealedLetter(int index, char letter) {
        tiles.get(index).setLetter(String.valueOf(letter));
        describe(index);
    }

    private void describe(int index) {
        LetterTileView tile = tiles.get(index);
        String position = getContext().getString(R.string.game_tile_description, index + 1, tiles.size());
        tile.setContentDescription(tile.isFilled() ? position + ", " + tile.getText() : position);
    }

    private void onTileTapped(int index) {
        if (!locked && tiles.get(index).isOpen()) {
            moveCursor(index);
        }
        showKeyboard();
    }

    private void moveCursor(int index) {
        if (cursor >= 0 && cursor < tiles.size()) {
            tiles.get(cursor).setActive(false);
        }
        cursor = index;
        if (cursor >= 0) {
            tiles.get(cursor).setActive(true);
            bringCursorIntoView();
        }
    }

    /** Yazılan kutu klavyenin altında kaldıysa görünene kadar kaydırır. */
    void bringCursorIntoView() {
        if (cursor >= 0) {
            View tile = tiles.get(cursor);
            post(() -> tile.requestRectangleOnScreen(new Rect(0, 0, tile.getWidth(), tile.getHeight()), false));
        }
    }

    private int nextOpen(int from) {
        for (int i = from + 1; i < tiles.size(); i++) {
            if (tiles.get(i).isOpen()) {
                return i;
            }
        }
        return -1;
    }

    private int previousOpen(int from) {
        for (int i = from - 1; i >= 0; i--) {
            if (tiles.get(i).isOpen()) {
                return i;
            }
        }
        return -1;
    }

    // --- Yazma ---

    private void insert(@NonNull CharSequence letters) {
        for (int i = 0; i < letters.length(); i++) {
            char letter = letters.charAt(i);
            if (locked || cursor < 0 || !(numeric ? Character.isDigit(letter) : Character.isLetterOrDigit(letter))) {
                continue;
            }
            int index = cursor;
            tiles.get(index).setLetter(WordAnswer.upper(String.valueOf(letter)).substring(0, 1));
            describe(index);
            int next = nextOpen(index);
            if (next >= 0) {
                moveCursor(next); // Son kutuda kalınır; yazılan harf öncekinin yerine geçer
            }
            notifyEdited();
        }
    }

    /** Dolu kutuyu boşaltır; kutu zaten boşsa önceki açık kutuya geçip onu boşaltır. */
    private void deleteLetter() {
        if (locked || cursor < 0) {
            return;
        }
        if (!tiles.get(cursor).isFilled()) {
            int previous = previousOpen(cursor);
            if (previous < 0) {
                return;
            }
            moveCursor(previous);
        }
        tiles.get(cursor).setLetter("");
        describe(cursor);
        notifyEdited();
    }

    private void notifyEdited() {
        if (listener != null) {
            listener.onLettersEdited();
        }
    }

    private void submit() {
        if (listener != null) {
            listener.onSubmit();
        }
    }

    // --- Klavye ---

    private InputMethodManager inputManager() {
        return (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    }

    void showKeyboard() {
        requestFocus();
        inputManager().showSoftInput(this, 0);
    }

    @Override
    public boolean onCheckIsTextEditor() {
        return true;
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo info) {
        info.inputType = numeric
                ? InputType.TYPE_CLASS_NUMBER
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        info.imeOptions = EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | EditorInfo.IME_FLAG_NO_FULLSCREEN;
        info.initialSelStart = 1;
        info.initialSelEnd = 1;
        return new BoardConnection(this);
    }

    /** Fiziksel klavye ve tuş olayı gönderen ekran klavyeleri. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            deleteLetter();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            submit();
            return true;
        }
        int letter = event.getUnicodeChar();
        if (letter > 0 && Character.isLetterOrDigit(letter)) {
            insert(String.valueOf((char) letter));
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** Klavyeden gelen metni kutulara aktarır; metin burada ayrıca saklanmaz. */
    private static final class BoardConnection extends BaseInputConnection {

        private final WordBoardView board;
        /** Klavyenin henüz kesinleştirmediği, kutulara zaten yazılmış metin. */
        private String composing = "";

        BoardConnection(WordBoardView board) {
            super(board, true);
            this.board = board;
        }

        @Override
        public boolean setComposingText(CharSequence text, int newCursorPosition) {
            replaceComposing(text.toString());
            return true;
        }

        @Override
        public boolean commitText(CharSequence text, int newCursorPosition) {
            replaceComposing(text.toString());
            composing = "";
            return true;
        }

        @Override
        public boolean finishComposingText() {
            composing = "";
            return true;
        }

        /** Yalnızca değişen son bölümü siler ve yazar. */
        private void replaceComposing(String text) {
            int same = 0;
            while (same < composing.length() && same < text.length()
                    && composing.charAt(same) == text.charAt(same)) {
                same++;
            }
            for (int i = composing.length(); i > same; i--) {
                board.deleteLetter();
            }
            board.insert(text.substring(same));
            composing = text;
        }

        @Override
        public boolean deleteSurroundingText(int beforeLength, int afterLength) {
            for (int i = 0; i < beforeLength; i++) {
                board.deleteLetter();
            }
            return true;
        }

        @Override
        public boolean deleteSurroundingTextInCodePoints(int beforeLength, int afterLength) {
            return deleteSurroundingText(beforeLength, afterLength);
        }

        @Override
        public CharSequence getTextBeforeCursor(int length, int flags) {
            return length > 0 ? " " : ""; // Boş dönerse bazı klavyeler silme tuşunu iletmez
        }

        @Override
        public int getCursorCapsMode(int reqModes) {
            return reqModes & TextUtils.CAP_MODE_CHARACTERS;
        }

        @Override
        public boolean performEditorAction(int actionCode) {
            board.submit();
            return true;
        }
    }
}
