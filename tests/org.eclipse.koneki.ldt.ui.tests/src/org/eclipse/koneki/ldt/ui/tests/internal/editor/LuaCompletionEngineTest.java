/*******************************************************************************
 * Copyright (c) 2026 Avala and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *******************************************************************************/
package org.eclipse.koneki.ldt.ui.tests.internal.editor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import junit.framework.TestCase;

import org.eclipse.dltk.compiler.env.IModuleSource;
import org.eclipse.dltk.core.CompletionProposal;
import org.eclipse.dltk.core.CompletionRequestor;
import org.eclipse.dltk.core.IModelElement;
import org.eclipse.dltk.core.ISourceModule;
import org.eclipse.koneki.ldt.ui.internal.editor.completion.LuaCompletionEngine;

public class LuaCompletionEngineTest extends TestCase {

	public void testCompleteIgnoresNullModule() {
		new LuaCompletionEngine().complete(null, 0, 0);
	}

	public void testCompleteIgnoresMissingRequestor() {
		new LuaCompletionEngine().complete(new InMemoryModuleSource("local value = 1", sourceModule()), 5, 0); //$NON-NLS-1$
	}

	public void testCompleteIgnoresMissingSourceModule() {
		LuaCompletionEngine engine = new LuaCompletionEngine();
		RecordingCompletionRequestor requestor = new RecordingCompletionRequestor();
		engine.setRequestor(requestor);

		engine.complete(new InMemoryModuleSource("local value = 1", null), 5, 0); //$NON-NLS-1$

		assertEquals(0, requestor.proposals.size());
	}

	public void testCompleteIgnoresNullSourceContents() {
		LuaCompletionEngine engine = new LuaCompletionEngine();
		RecordingCompletionRequestor requestor = new RecordingCompletionRequestor();
		engine.setRequestor(requestor);

		engine.complete(new InMemoryModuleSource(null, sourceModule()), 5, 0);

		assertEquals(0, requestor.proposals.size());
	}

	public void testCompleteIgnoresInvalidPosition() {
		LuaCompletionEngine engine = new LuaCompletionEngine();
		RecordingCompletionRequestor requestor = new RecordingCompletionRequestor();
		engine.setRequestor(requestor);

		engine.complete(new InMemoryModuleSource("local value = 1", sourceModule()), 99, 0); //$NON-NLS-1$

		assertEquals(0, requestor.proposals.size());
	}

	public void testWordStartingReturnsEmptyForInvalidContent() throws Exception {
		LuaCompletionEngine engine = new LuaCompletionEngine();

		assertEquals("", invokeGetWordStarting(engine, null, 4)); //$NON-NLS-1$
		assertEquals("", invokeGetWordStarting(engine, "local", -1)); //$NON-NLS-1$ //$NON-NLS-2$
		assertEquals("", invokeGetWordStarting(engine, "local", 6)); //$NON-NLS-1$ //$NON-NLS-2$
	}

	public void testWordStartingStopsAtConcatenation() throws Exception {
		LuaCompletionEngine engine = new LuaCompletionEngine();

		assertEquals("", invokeGetWordStarting(engine, "value..", 7)); //$NON-NLS-1$ //$NON-NLS-2$
		assertEquals("field", invokeGetWordStarting(engine, "value..field", 12)); //$NON-NLS-1$ //$NON-NLS-2$
	}

	public void testExpressionIdentifiersAcceptsTrailingMemberOperator() throws Exception {
		List<String> identifiers = new ArrayList<String>();
		Character operator = invokeGetExpressionIdentifiers(new LuaCompletionEngine(), "object.", identifiers); //$NON-NLS-1$

		assertEquals(Character.valueOf('.'), operator);
		assertEquals(2, identifiers.size());
		assertEquals("object", identifiers.get(0)); //$NON-NLS-1$
		assertEquals("", identifiers.get(1)); //$NON-NLS-1$
	}

	public void testExpressionIdentifiersRejectsMalformedInvokeOperator() throws Exception {
		List<String> identifiers = new ArrayList<String>();
		Character operator = invokeGetExpressionIdentifiers(new LuaCompletionEngine(), "object::field", identifiers); //$NON-NLS-1$

		assertNull(operator);
	}

	private String invokeGetWordStarting(final LuaCompletionEngine engine, final String content, final int position) throws Exception {
		Method method = LuaCompletionEngine.class.getDeclaredMethod("getWordStarting", String.class, Integer.TYPE); //$NON-NLS-1$
		method.setAccessible(true);
		return (String) method.invoke(engine, content, Integer.valueOf(position));
	}

	@SuppressWarnings("unchecked")
	private Character invokeGetExpressionIdentifiers(final LuaCompletionEngine engine, final String content, final List<String> identifiers)
			throws Exception {
		Method method = LuaCompletionEngine.class.getDeclaredMethod("getExpressionIdentifiers", String.class, List.class); //$NON-NLS-1$
		method.setAccessible(true);
		return (Character) method.invoke(engine, content, identifiers);
	}

	private static ISourceModule sourceModule() {
		return (ISourceModule) Proxy.newProxyInstance(LuaCompletionEngineTest.class.getClassLoader(), new Class[] { ISourceModule.class },
				new InvocationHandler() {
					public Object invoke(Object proxy, Method method, Object[] args) {
						String methodName = method.getName();
						if ("getElementType".equals(methodName)) //$NON-NLS-1$
							return Integer.valueOf(IModelElement.SOURCE_MODULE);
						if ("getElementName".equals(methodName)) //$NON-NLS-1$
							return "in-memory.lua"; //$NON-NLS-1$
						if ("exists".equals(methodName) || "isReadOnly".equals(methodName) || "isWorkingCopy".equals(methodName) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
								|| "isPrimary".equals(methodName) || "isBuiltin".equals(methodName) || "isBinary".equals(methodName)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
							return Boolean.FALSE;
						if ("getSource".equals(methodName)) //$NON-NLS-1$
							return ""; //$NON-NLS-1$
						if ("getSourceAsCharArray".equals(methodName)) //$NON-NLS-1$
							return new char[0];
						if ("getTypes".equals(methodName) || "getAllTypes".equals(methodName)) //$NON-NLS-1$ //$NON-NLS-2$
							return null;
						if (method.getReturnType().isPrimitive()) {
							if (Boolean.TYPE.equals(method.getReturnType()))
								return Boolean.FALSE;
							return Integer.valueOf(0);
						}
						return null;
					}
				});
	}

	private static class RecordingCompletionRequestor extends CompletionRequestor {
		private final List<CompletionProposal> proposals = new ArrayList<CompletionProposal>();

		public void accept(final CompletionProposal proposal) {
			proposals.add(proposal);
		}
	}

	private static class InMemoryModuleSource implements IModuleSource {
		private final String source;
		private final IModelElement modelElement;

		private InMemoryModuleSource(final String source, final IModelElement modelElement) {
			this.source = source;
			this.modelElement = modelElement;
		}

		public String getFileName() {
			return "in-memory.lua"; //$NON-NLS-1$
		}

		public String getSourceContents() {
			return source;
		}

		public char[] getContentsAsCharArray() {
			return source == null ? null : source.toCharArray();
		}

		public IModelElement getModelElement() {
			return modelElement;
		}
	}
}
