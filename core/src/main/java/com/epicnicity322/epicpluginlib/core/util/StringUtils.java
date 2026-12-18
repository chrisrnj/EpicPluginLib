/*
 * EpicPluginLib - Library with basic utilities for Minecraft plugins.
 * Copyright (C) 2024-2026 Christiano Rangel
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
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.epicnicity322.epicpluginlib.core.util;

import com.epicnicity322.epicpluginlib.core.lang.LanguageHolder;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.StringTokenizer;
import java.util.function.Function;

public final class StringUtils
{
    private StringUtils()
    {
    }

    /**
     * Returns the default value in case the string is null or is empty.
     *
     * @param value        The string to get.
     * @param defaultValue The string to be returned if the value is null or empty.
     * @return The string or the default string. Null only if defaultValue is null and value didn't pass the test.
     */
    @Contract("null,_ -> param2")
    public static @Nullable String getOrDefault(@Nullable String value, @Nullable String defaultValue)
    {
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    /**
     * Counts the amount of a char in a string.
     *
     * @param string  The string to count how many chars.
     * @param toCount The char you want to count in the string.
     * @return The amount of this char in the string.
     */
    public static int count(@NotNull String string, char toCount)
    {
        int count = 0, length = string.length();

        for (int i = 0; i < length; i++)
            if (string.charAt(i) == toCount) count++;

        return count;
    }

    /**
     * Checks if a string is a valid decimal number. This will return true doesn't matter the number length so you might
     * not want to use this if you want to fail when number is greater than {@link Long#MAX_VALUE} or lower than
     * {@link Long#MIN_VALUE}.
     *
     * @param value The string you want to check if is a number.
     * @return true if the string is a number.
     */
    @Contract("null -> false")
    public static boolean isNumeric(@Nullable String value)
    {
        if (value == null) return false;

        int length = value.length();

        if (length == 0) return false;

        int i = 0;

        if (value.charAt(0) == '-') {
            if (length == 1) return false;

            i = 1;
        }

        boolean decimal = false;

        for (; i < length; i++) {
            char c = value.charAt(i);

            if (c == '.') {
                if (decimal) return false;
                decimal = true;
            } else if (c < '0' || c > '9') return false;
        }

        return true;
    }

    /**
     * Breaks lines automatically of a text to make it fit in an item's lore. This is useful to make so the lore doesn't
     * clip through the edge of the player's screen.
     * <p>
     * If a line's length is greater than the maxCharactersPerLine, the line breaks.
     * <p>
     * Here's an example of how the final lore will look like if the maxCharactersPerLine limit is 35 and maxLines is 5:
     * <blockquote>
     * Lorem ipsum dolor sit amet,<br>
     * consectetur adipiscing elit, sed do<br>
     * eiusmod tempor incididunt ut labore<br>
     * et dolore magna aliqua. Ut enim ad<br>
     * minim veniam, quis nostrud...
     * </blockquote>
     *
     * @param lore                     The text to break lines.
     * @param maxCharactersPerLine     The max characters each line of the text is allowed to have. Usually the lore can have up to 40 characters without clipping through the screen.
     * @param maxLines                 The max lines the text will have, a "..." will be appended to the end if the text has more than this limit. Use -1 for no limit.
     * @param lengthAlreadyInFirstLine If you want to place this text after something already in the lore, specify the length of the line here to format properly.
     * @param lineBreak                What to use at the end of every line.
     * @return The formatted lore text.
     */
    public static @NotNull String breakLore(@NotNull String lore, int maxCharactersPerLine, int maxLines, int lengthAlreadyInFirstLine, @NotNull String lineBreak)
    {
        StringTokenizer tokenizer = new StringTokenizer(lore, " ");
        StringBuilder builder = new StringBuilder();
        int currentLineLength = lengthAlreadyInFirstLine;
        int lineCount = 1;

        while (tokenizer.hasMoreTokens()) {
            String word = tokenizer.nextToken();

            if (currentLineLength + word.length() > maxCharactersPerLine) {
                if (maxLines != -1 && ++lineCount > maxLines) {
                    // Removing space and putting "..." at the end.
                    switch (builder.charAt(builder.length() - 2)) {
                        case ',':
                        case '.':
                        case '!':
                        case '?':
                        case ':':
                        case ';':
                            break;
                        default:
                            builder.deleteCharAt(builder.length() - 1);
                    }

                    builder.append("...").append(' ');
                    break;
                }

                builder.append(lineBreak);
                currentLineLength = 0;
            }

            currentLineLength += word.length() + 1;
            builder.append(word).append(' ');
        }

        return builder.substring(0, builder.length() - 1);
    }

    /**
     * Formats a collection into a nice and readable String. A language is required to obtain the values of 'List.None',
     * 'List.And', 'List.And Two', 'List.Separator', 'List.Color', and 'List.Alternate Color'.
     * <p>
     * Passing a list with elements [A,B,C] would return the following String: "A, B, and C" (the final period must be
     * added manually). That's if 'List.Separator' is set to ", " and 'List.And' is set to ", and ". If the list is
     * empty, or all elements of the list formatted into an empty string, 'List.None' is returned.
     * <p>
     * Each element is prefixed by the value of 'List.Color', if it's present in the language file.
     * 'List.Alternate Color' is used for alternating prefixes.
     * <p>
     * 'List.And Two' is used as a separator when the list has only two elements.
     *
     * @param list The list to go through elements.
     * @param lang The language holder to obtain the translations.
     * @param name The name formatting function for each element of the list.
     * @param <T>  The type of the collection.
     * @return A collection formatted into a nice and readable String.
     * @since 3.1
     */
    public static <T> @NotNull String listToString(@NotNull Collection<@NotNull T> list, @NotNull LanguageHolder<?, ?> lang, @NotNull Function<@NotNull T, @Nullable String> name)
    {
        return listToString(list, lang, name, true, true);
    }

    /**
     * Formats a collection into a nice and readable String. A language is required to obtain the values of 'List.None',
     * 'List.And', 'List.And Two', 'List.Separator', 'List.Color', and 'List.Alternate Color'.
     * <p>
     * Passing a list with elements [A,B,C] would return the following String: "A, B, and C" (the final period must be
     * added manually). That's if 'List.Separator' is set to ", " and 'List.And' is set to ", and ". If the list is
     * empty, or all elements of the list formatted into an empty string, 'List.None' is returned.
     * <p>
     * Each element is prefixed by the value of 'List.Color', if it's present in the language file.
     * 'List.Alternate Color' is used for alternating prefixes.
     * <p>
     * 'List.And Two' is used as a separator when the list has only two elements.
     *
     * @param list        The list to go through elements.
     * @param lang        The language holder to obtain the translations.
     * @param name        The name formatting function for each element of the list.
     * @param useAnd      Whether to use 'List.And' as the last separator of the list.
     * @param colorPrefix Whether 'List.Color' will be appended as a prefix before each element.
     * @param <T>         The type of the collection.
     * @return A collection formatted into a nice and readable String.
     * @since 3.1
     */
    public static <T> @NotNull String listToString(@NotNull Collection<@NotNull T> list, @NotNull LanguageHolder<?, ?> lang, @NotNull Function<@NotNull T, @Nullable String> name, boolean useAnd, boolean colorPrefix)
    {
        if (list.isEmpty()) lang.get("List.None");

        ArrayList<String> names = new ArrayList<>(list.size());
        for (T element : list) {
            String applied = name.apply(element);
            if (applied != null && !applied.isEmpty()) names.add(applied);
        }

        int size = names.size();
        if (size == 0) lang.get("List.None");

        String separator = lang.get("List.Separator", ", ");
        String and = useAnd ? lang.get("List.And", separator) : separator;
        String andTwo = useAnd ? lang.get("List.And Two", and) : separator;
        String color = colorPrefix ? lang.get("List.Color", "") : "";
        String alternateColor = colorPrefix ? lang.get("List.Alternate Color", color) : "";

        StringBuilder formatted = new StringBuilder();

        for (int i = 0; i < size; i++) {
            if (i > 0) {
                if (i == size - 1) formatted.append(size == 2 ? andTwo : and);
                else formatted.append(separator);
            }

            if (colorPrefix) formatted.append(i % 2 == 0 ? color : alternateColor);
            formatted.append(names.get(i));
        }

        return formatted.toString();
    }
}
