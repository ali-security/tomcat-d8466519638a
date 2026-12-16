/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.catalina.session;

import java.io.File;

import org.junit.Assert;
import org.junit.Test;

import org.apache.catalina.Context;
import org.apache.catalina.Session;
import org.apache.catalina.startup.LoggingBaseTest;
import org.apache.tomcat.unittest.TesterContext;

public class TestFileStore extends LoggingBaseTest {

    private static final String SESSION_ID = "ABCDEF0123456789";
    private static final String FILE_EXT = ".session";


    @Test
    public void testSaveAndLoad() throws Exception {
        File storeDir = new File(getTemporaryDirectory(), "store");
        FileStore store = createStore(storeDir);

        store.save(createSession(store, SESSION_ID));
        Assert.assertTrue(new File(storeDir, SESSION_ID + FILE_EXT).isFile());
        Assert.assertEquals(1, store.getSize());

        Session loaded = store.load(SESSION_ID);
        Assert.assertNotNull(loaded);
        Assert.assertEquals(SESSION_ID, loaded.getIdInternal());

        store.remove(SESSION_ID);
        Assert.assertFalse(new File(storeDir, SESSION_ID + FILE_EXT).exists());
    }


    @Test
    public void testLoadPathTraversal() throws Exception {
        // An attacker controlled file that is outside of the storage directory
        File evilDir = new File(getTemporaryDirectory(), "evil");
        FileStore evilStore = createStore(evilDir);
        evilStore.save(createSession(evilStore, SESSION_ID));
        Assert.assertTrue(new File(evilDir, SESSION_ID + FILE_EXT).isFile());

        FileStore store = createStore(new File(getTemporaryDirectory(), "store"));

        // The session ID must not be able to reference (and deserialize) a
        // file outside of the storage directory
        Assert.assertNull(store.load("../evil/" + SESSION_ID));
    }


    @Test
    public void testLoadPathTraversalSiblingDirectory() throws Exception {
        // An attacker controlled file in a directory whose name starts with
        // the name of the storage directory
        File evilDir = new File(getTemporaryDirectory(), "store-evil");
        FileStore evilStore = createStore(evilDir);
        evilStore.save(createSession(evilStore, SESSION_ID));
        Assert.assertTrue(new File(evilDir, SESSION_ID + FILE_EXT).isFile());

        FileStore store = createStore(new File(getTemporaryDirectory(), "store"));

        Assert.assertNull(store.load("../store-evil/" + SESSION_ID));
    }


    @Test
    public void testSavePathTraversalSiblingDirectory() throws Exception {
        File evilDir = new File(getTemporaryDirectory(), "store-evil");
        Assert.assertTrue(evilDir.mkdirs());

        FileStore store = createStore(new File(getTemporaryDirectory(), "store"));

        store.save(createSession(store, "../store-evil/" + SESSION_ID));
        Assert.assertFalse(new File(evilDir, SESSION_ID + FILE_EXT).exists());
    }


    @Test
    public void testRemovePathTraversal() throws Exception {
        File evilDir = new File(getTemporaryDirectory(), "evil");
        FileStore evilStore = createStore(evilDir);
        evilStore.save(createSession(evilStore, SESSION_ID));
        File evilFile = new File(evilDir, SESSION_ID + FILE_EXT);
        Assert.assertTrue(evilFile.isFile());

        FileStore store = createStore(new File(getTemporaryDirectory(), "store"));

        store.remove("../evil/" + SESSION_ID);
        Assert.assertTrue(evilFile.isFile());
    }


    @Test
    public void testSavePathTraversal() throws Exception {
        File storeDir = new File(getTemporaryDirectory(), "store");
        FileStore store = createStore(storeDir);

        store.save(createSession(store, "../" + SESSION_ID));
        Assert.assertFalse(new File(getTemporaryDirectory(), SESSION_ID + FILE_EXT).exists());
    }


    private static FileStore createStore(File directory) {
        Context context = new TesterContext();
        StandardManager manager = new StandardManager();
        manager.setContext(context);

        FileStore store = new FileStore();
        store.setDirectory(directory.getAbsolutePath());
        store.setManager(manager);
        return store;
    }


    private static Session createSession(FileStore store, String id) {
        StandardSession session = new StandardSession(store.getManager());
        session.setValid(true);
        session.setCreationTime(System.currentTimeMillis());
        session.setMaxInactiveInterval(60);
        session.setId(id, false);
        return session;
    }
}
