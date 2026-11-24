/*
 * Copyright (C) 2023 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.intentresolver.util;

import android.app.Activity;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.UserHandle;

/** Authorizes supplied icon sources as the principal that supplied them, before any open. */
public final class SuppliedIconAccess {
    private SuppliedIconAccess() { }

    public static Icon forActivity(Context context, Icon icon) {
        int uid = -1;
        if (context instanceof Activity) {
            try {
                uid = ((Activity) context).getLaunchedFromUid();
            } catch (RuntimeException ignored) {
                // A missing originating principal cannot authorize a URI.
            }
        }
        return checked(context, icon, uid);
    }

    public static Icon checked(Context context, Icon icon, int sourceUid) {
        if (icon == null) return null;
        if (icon.getType() != Icon.TYPE_URI && icon.getType() != Icon.TYPE_URI_ADAPTIVE_BITMAP) {
            return icon;
        }
        if (sourceUid < 0 || !ContentResolver.SCHEME_CONTENT.equals(icon.getUri().getScheme())) {
            return null;
        }
        try {
            final int user = ContentProvider.getUserIdFromUri(icon.getUri(),
                    UserHandle.getUserId(sourceUid));
            if (user < 0) return null;
            final Uri uri = ContentProvider.maybeAddUserId(
                    ContentProvider.getUriWithoutUserId(icon.getUri()), user);
            if (context.checkContentUriPermissionFull(uri, -1, sourceUid,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
                return null;
            }
            return icon.getType() == Icon.TYPE_URI_ADAPTIVE_BITMAP
                    ? Icon.createWithAdaptiveBitmapContentUri(uri) : Icon.createWithContentUri(uri);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
