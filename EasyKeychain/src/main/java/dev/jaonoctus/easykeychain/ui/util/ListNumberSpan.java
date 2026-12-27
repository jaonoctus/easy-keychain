/*
 * Copyright (C) 2017 Schürmann & Breitmoser GbR
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package dev.jaonoctus.easykeychain.ui.util;


import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.LeadingMarginSpan;
import android.widget.TextView;

import org.sufficientlysecure.htmltextview.NumberSpan;


/**
 * Draws the number of a list item like NumberSpan does, but is not a ParcelableSpan.
 *
 * NumberSpan claims to be a BulletSpan when it is written to a Parcel, but writes less data than
 * one. Accessibility services then can not read the text at all.
 */
public class ListNumberSpan implements LeadingMarginSpan {
    private final NumberSpan numberSpan;
    // NumberSpan only draws where the text says that it starts
    private final SpannableString numberSpanText = new SpannableString(" ");

    private ListNumberSpan(NumberSpan numberSpan) {
        this.numberSpan = numberSpan;
        numberSpanText.setSpan(numberSpan, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    /** Call this after every HtmlTextView.setHtml() with a text that can have numbered lists. */
    public static void replaceNumberSpans(TextView textView) {
        if (!(textView.getText() instanceof Spannable)) {
            return;
        }
        Spannable text = (Spannable) textView.getText();
        for (NumberSpan numberSpan : text.getSpans(0, text.length(), NumberSpan.class)) {
            int start = text.getSpanStart(numberSpan);
            int end = text.getSpanEnd(numberSpan);
            int flags = text.getSpanFlags(numberSpan);
            text.removeSpan(numberSpan);
            text.setSpan(new ListNumberSpan(numberSpan), start, end, flags);
        }
    }

    @Override
    public int getLeadingMargin(boolean first) {
        return numberSpan.getLeadingMargin(first);
    }

    @Override
    public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom,
            CharSequence text, int start, int end, boolean first, Layout layout) {
        if (((Spanned) text).getSpanStart(this) == start) {
            numberSpan.drawLeadingMargin(
                    c, p, x, dir, top, baseline, bottom, numberSpanText, 0, 1, first, layout);
        }
    }
}
