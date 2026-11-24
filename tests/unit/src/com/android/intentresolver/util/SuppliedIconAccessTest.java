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

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import org.junit.Test;

public class SuppliedIconAccessTest {
    @Test
    public void independentResolverAccessCannotAuthorizeTheSender() {
        final Context context = mock(Context.class);
        when(context.checkContentUriPermissionFull(any(), anyInt(), eq(1234), anyInt()))
                .thenReturn(PackageManager.PERMISSION_DENIED);
        assertNull(SuppliedIconAccess.checked(context,
                Icon.createWithContentUri("content://media/image/1"), 1234));
        verify(context).checkContentUriPermissionFull(Uri.parse("content://0@media/image/1"),
                -1, 1234, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    @Test
    public void authorizedProfileIsUsedForBothCheckAndOpen() {
        final Context context = mock(Context.class);
        final int uid = 1001234;
        when(context.checkContentUriPermissionFull(any(), anyInt(), eq(uid), anyInt()))
                .thenReturn(PackageManager.PERMISSION_GRANTED);
        final Icon result = SuppliedIconAccess.checked(context,
                Icon.createWithContentUri("content://media/image/1"), uid);
        assertNotNull(result);
        assertEquals("content://10@media/image/1", result.getUri().toString());
        verify(context).checkContentUriPermissionFull(result.getUri(), -1, uid,
                Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    @Test
    public void externalFilesystemSourcesAndUnknownPrincipalsAreRefused() {
        final Context context = mock(Context.class);
        assertNull(SuppliedIconAccess.checked(context,
                Icon.createWithContentUri("file:///private.png"), 1234));
        assertNull(SuppliedIconAccess.checked(context,
                Icon.createWithContentUri("/private.png"), 1234));
        assertNull(SuppliedIconAccess.checked(context,
                Icon.createWithContentUri("content://media/image/1"), -1));
        verifyNoInteractions(context);
    }
}
