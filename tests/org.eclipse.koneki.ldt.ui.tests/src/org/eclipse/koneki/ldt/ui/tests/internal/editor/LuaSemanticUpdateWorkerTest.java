/*******************************************************************************
 * Copyright (c) 2026 Avala and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *******************************************************************************/
package org.eclipse.koneki.ldt.ui.tests.internal.editor;

import junit.framework.TestCase;

import org.eclipse.dltk.compiler.env.IModuleSource;
import org.eclipse.dltk.core.IModelElement;
import org.eclipse.dltk.ui.editor.highlighting.AbortSemanticHighlightingException;
import org.eclipse.dltk.ui.editor.highlighting.ISemanticHighlightingRequestor;
import org.eclipse.koneki.ldt.ui.internal.editor.text.LuaSemanticUpdateWorker;

public class LuaSemanticUpdateWorkerTest extends TestCase {

	public void testNullCodeAbortsSemanticHighlighting() {
		assertAborts(null, new RecordingHighlightingRequestor());
	}

	public void testNullRequestorAbortsSemanticHighlighting() {
		assertAborts(new InMemoryModuleSource("local value = 1"), null); //$NON-NLS-1$
	}

	private void assertAborts(final IModuleSource source, final ISemanticHighlightingRequestor requestor) {
		try {
			new LuaSemanticUpdateWorker().process(source, requestor);
			fail("Expected semantic highlighting to abort."); //$NON-NLS-1$
		} catch (AbortSemanticHighlightingException e) {
			assertTrue(true);
		}
	}

	private static class RecordingHighlightingRequestor implements ISemanticHighlightingRequestor {
		public void addPosition(int start, int end, String highlightingKey) {
		}
	}

	private static class InMemoryModuleSource implements IModuleSource {
		private final String source;

		private InMemoryModuleSource(final String source) {
			this.source = source;
		}

		public String getFileName() {
			return "in-memory.lua"; //$NON-NLS-1$
		}

		public String getSourceContents() {
			return source;
		}

		public char[] getContentsAsCharArray() {
			return source.toCharArray();
		}

		public IModelElement getModelElement() {
			return null;
		}
	}
}
