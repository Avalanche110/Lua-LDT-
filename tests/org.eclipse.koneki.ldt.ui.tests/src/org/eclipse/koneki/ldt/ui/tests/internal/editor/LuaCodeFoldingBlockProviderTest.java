/*******************************************************************************
 * Copyright (c) 2026 Avala and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *******************************************************************************/
package org.eclipse.koneki.ldt.ui.tests.internal.editor;

import junit.framework.TestCase;

import org.eclipse.dltk.core.IModelElement;
import org.eclipse.dltk.ui.text.folding.IFoldingBlockKind;
import org.eclipse.dltk.ui.text.folding.IFoldingBlockRequestor;
import org.eclipse.dltk.ui.text.folding.IFoldingContent;
import org.eclipse.jface.text.IRegion;
import org.eclipse.koneki.ldt.ui.internal.editor.text.folding.LuaCodeFoldingBlockProvider;

public class LuaCodeFoldingBlockProviderTest extends TestCase {

	public void testIgnoresNullContent() {
		LuaCodeFoldingBlockProvider provider = new LuaCodeFoldingBlockProvider();

		provider.computeFoldableBlocks(null);
	}

	public void testIgnoresContentWithoutRequestor() {
		LuaCodeFoldingBlockProvider provider = new LuaCodeFoldingBlockProvider();

		provider.computeFoldableBlocks(new InMemoryFoldingContent("function test()\nend")); //$NON-NLS-1$
	}

	public void testIgnoresContentWithoutSourceModule() {
		LuaCodeFoldingBlockProvider provider = new LuaCodeFoldingBlockProvider();
		RecordingRequestor requestor = new RecordingRequestor();
		provider.setRequestor(requestor);

		provider.computeFoldableBlocks(new InMemoryFoldingContent("function test()\nend")); //$NON-NLS-1$

		assertEquals(0, requestor.acceptedBlocks);
	}

	private static class RecordingRequestor implements IFoldingBlockRequestor {
		private int acceptedBlocks;

		public void acceptBlock(int start, int end, IFoldingBlockKind kind, Object extra, boolean collapse) {
			acceptedBlocks++;
		}
	}

	private static class InMemoryFoldingContent implements IFoldingContent {
		private final String source;

		private InMemoryFoldingContent(final String source) {
			this.source = source;
		}

		public String get(final int offset, final int length) {
			return source.substring(offset, offset + length);
		}

		public String get(final IRegion region) {
			return get(region.getOffset(), region.getLength());
		}

		public String substring(final int start, final int end) {
			return source.substring(start, end);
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
