package com.etheller.warsmash.parsers.fdf.frames;

/** Break opportunities around CJK characters, keeping opening and closing punctuation with their text. */
final class CjkLineBreaks {
    private CjkLineBreaks() {
    }

    static boolean before(final CharSequence word, final char next) {
        if (word.length() == 0 || Character.isWhitespace(next) || Character.isLowSurrogate(next)) {
            return false;
        }
        final int previous = Character.codePointBefore(word, word.length());
        final int type = Character.getType(next);
        if (type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK || next == '\u200d' || previous == 0x200d) {
            return false;
        }
        if (opens(previous) || closes(next)) {
            return false;
        }
        return isCjk(previous) || isCjk(next);
    }

    private static boolean opens(final int codePoint) {
        final int type = Character.getType(codePoint);
        return type == Character.START_PUNCTUATION || type == Character.INITIAL_QUOTE_PUNCTUATION;
    }

    private static boolean closes(final int codePoint) {
        final int type = Character.getType(codePoint);
        return type == Character.END_PUNCTUATION || type == Character.FINAL_QUOTE_PUNCTUATION
                || ",.;:!?%‰，。；：！？、．％…‥".indexOf(codePoint) >= 0;
    }

    private static boolean isCjk(final int codePoint) {
        return Character.isIdeographic(codePoint)
                || (codePoint >= 0x3000 && codePoint <= 0x30ff)
                || (codePoint >= 0x3100 && codePoint <= 0x312f)
                || (codePoint >= 0x31a0 && codePoint <= 0x31bf)
                || (codePoint >= 0x31f0 && codePoint <= 0x31ff)
                || (codePoint >= 0xac00 && codePoint <= 0xd7af)
                || (codePoint >= 0xff01 && codePoint <= 0xff60);
    }
}
