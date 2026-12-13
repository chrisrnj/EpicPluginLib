/*
 * EpicPluginLib - Library with basic utilities for Minecraft plugins.
 * Copyright (C) 2026 Christiano Rangel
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

package com.epicnicity322.epicpluginlib.core.logger;

import org.jetbrains.annotations.NotNull;

public interface ErrorReport
{
    /**
     * Prints an error report to a log file.
     *
     * @param throwable The throwable to print the stack trace.
     * @param title     The title that's gonna go on top of the stack trace.
     * @return A new {@link ErrorReport} instance for reporting further errors.
     * @since 3.1
     */
    @NotNull ErrorReport handle(@NotNull Throwable throwable, @NotNull String title);
}
