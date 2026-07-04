/*******************************************************************************
 * Copyright (c) 2026 Avala and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *******************************************************************************/
package org.eclipse.koneki.ldt.ui.tests.internal.editor;

import java.util.List;

import junit.framework.TestCase;

import org.eclipse.dltk.ui.text.completion.ContentAssistInvocationContext;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.templates.DocumentTemplateContext;
import org.eclipse.jface.text.templates.TemplateContext;
import org.eclipse.jface.text.templates.TemplateContextType;
import org.eclipse.koneki.ldt.ui.internal.editor.completion.LuaDocumentorCompletionProposalComputer;
import org.eclipse.koneki.ldt.ui.internal.editor.templates.LuaScriptTemplateVariables;
import org.junit.Test;

public class LuaEditorTextHelperStabilityTest extends TestCase {

	@Test
	public void testDocumentorCompletionIgnoresMissingContext() {
		List<?> proposals = new LuaDocumentorCompletionProposalComputer().computeCompletionProposals(null, null);

		assertNotNull(proposals);
		assertTrue(proposals.isEmpty());
	}

	@Test
	public void testDocumentorCompletionIgnoresInvalidOffset() {
		Document document = new Document("--- @param"); //$NON-NLS-1$
		ContentAssistInvocationContext context = new ContentAssistInvocationContext(document, document.getLength() + 1);

		List<?> proposals = new LuaDocumentorCompletionProposalComputer().computeCompletionProposals(context, null);

		assertNotNull(proposals);
		assertTrue(proposals.isEmpty());
	}

	@Test
	public void testTemplateVariablesIgnoreNonScriptContext() {
		TemplateContext context = new DocumentTemplateContext(new TemplateContextType("plain"), new Document(""), 0, 0); //$NON-NLS-1$ //$NON-NLS-2$

		assertNull(new ExposedSourceModuleResolver().resolveFor(context));
		assertNull(new ExposedFullSourceModuleResolver().resolveFor(context));
	}

	private static class ExposedSourceModuleResolver extends LuaScriptTemplateVariables.SourceModuleTemplateVariableResolver {
		private String resolveFor(final TemplateContext context) {
			return resolve(context);
		}
	}

	private static class ExposedFullSourceModuleResolver extends LuaScriptTemplateVariables.FullSourceModuleTemplateVariableResolver {
		private String resolveFor(final TemplateContext context) {
			return resolve(context);
		}
	}
}
