/*******************************************************************************
 * Copyright (c) 2009, 2011 Sierra Wireless and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *     Sierra Wireless - initial API and implementation
 *******************************************************************************/

/**
 * @author	Kevin KIN-FOO <kkinfoo@anyware-tech.com>
 * @date $Date$
 * $Author$
 * $Id$
 */
package org.eclipse.koneki.ldt.core.tests.internal.ast;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import junit.framework.TestCase;

import org.eclipse.dltk.compiler.IElementRequestor.FieldInfo;
import org.eclipse.dltk.compiler.IElementRequestor.TypeInfo;
import org.eclipse.dltk.compiler.ISourceElementRequestor;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.Item;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.RecordTypeDef;
import org.eclipse.koneki.ldt.core.internal.ast.parser.LuaSourceElementParser;
import org.eclipse.koneki.ldt.core.internal.ast.parser.LuaSourceElementRequestorVisitor;
import org.eclipse.koneki.ldt.core.internal.ast.parser.LuaSourceParser;

/**
 * The Class TestSourceElementRequestVisitor aims to provide a way to trace how AST from {@linkplain LuaSourceParser} behaves.
 */
public class TestSourceElementRequestVisitor extends TestCase {

	/**
	 * Test source element request visitor.
	 */
	public void testSourceElementRequestVisitor() {
		LuaSourceElementParser visitor = new LuaSourceElementParser();
		assertNotNull("Visitor from element parser is not defined.", visitor.createVisitor()); //$NON-NLS-1$
	}

	public void testVisitorIgnoresNamelessItem() throws Exception {
		RecordingRequestor requestor = new RecordingRequestor();
		LuaSourceElementRequestorVisitor visitor = new LuaSourceElementRequestorVisitor(requestor.proxy());

		assertFalse(visitor.visit(new Item()));
		assertEquals(0, requestor.enterFieldCount);
		assertEquals(0, requestor.enterMethodCount);
	}

	public void testVisitorIgnoresNamelessRecordType() throws Exception {
		RecordingRequestor requestor = new RecordingRequestor();
		LuaSourceElementRequestorVisitor visitor = new LuaSourceElementRequestorVisitor(requestor.proxy());

		assertFalse(visitor.visit(new RecordTypeDef()));
		assertFalse(visitor.endvisit(new RecordTypeDef()));
		assertEquals(0, requestor.enterTypeCount);
		assertEquals(0, requestor.exitTypeCount);
	}

	public void testVisitorHandlesRecordTypeWithoutLuaFileApi() throws Exception {
		RecordingRequestor requestor = new RecordingRequestor();
		LuaSourceElementRequestorVisitor visitor = new LuaSourceElementRequestorVisitor(requestor.proxy());
		RecordTypeDef record = recordType("Record", 3, 9); //$NON-NLS-1$

		assertTrue(visitor.visit(record));
		assertTrue(visitor.endvisit(record));
		assertEquals(1, requestor.enterTypeCount);
		assertEquals(1, requestor.exitTypeCount);
		assertEquals("Record", requestor.lastTypeInfo.name); //$NON-NLS-1$
	}

	public void testVisitorClampsInvalidItemOffsets() throws Exception {
		RecordingRequestor requestor = new RecordingRequestor();
		LuaSourceElementRequestorVisitor visitor = new LuaSourceElementRequestorVisitor(requestor.proxy());
		Item item = item("field", -10, -1); //$NON-NLS-1$

		assertTrue(visitor.visit(item));
		assertEquals(1, requestor.enterFieldCount);
		assertEquals(0, requestor.lastFieldInfo.nameSourceStart);
		assertEquals(0, requestor.lastFieldInfo.nameSourceEnd);
		assertEquals(0, requestor.lastExitFieldEnd);
	}

	public void testVisitorIgnoresNamedItemWithoutRequestor() throws Exception {
		LuaSourceElementRequestorVisitor visitor = new LuaSourceElementRequestorVisitor(null);

		assertFalse(visitor.visit(item("field", 0, 5))); //$NON-NLS-1$
	}

	private static Item item(final String name, final int start, final int end) {
		Item item = new Item();
		item.setName(name);
		item.setStart(start);
		item.setEnd(end);
		return item;
	}

	private static RecordTypeDef recordType(final String name, final int start, final int end) {
		RecordTypeDef record = new RecordTypeDef();
		record.setName(name);
		record.setStart(start);
		record.setEnd(end);
		return record;
	}

	private static class RecordingRequestor implements InvocationHandler {
		private int enterFieldCount;
		private int enterMethodCount;
		private int enterTypeCount;
		private int exitTypeCount;
		private int lastExitFieldEnd;
		private FieldInfo lastFieldInfo;
		private TypeInfo lastTypeInfo;

		private ISourceElementRequestor proxy() {
			return (ISourceElementRequestor) Proxy.newProxyInstance(getClass().getClassLoader(),
					new Class[] { ISourceElementRequestor.class }, this);
		}

		public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
			String name = method.getName();
			if ("enterField".equals(name)) { //$NON-NLS-1$
				enterFieldCount++;
				lastFieldInfo = (FieldInfo) args[0];
			} else if ("exitField".equals(name)) { //$NON-NLS-1$
				lastExitFieldEnd = ((Integer) args[0]).intValue();
			} else if ("enterMethod".equals(name)) { //$NON-NLS-1$
				enterMethodCount++;
			} else if ("enterType".equals(name)) { //$NON-NLS-1$
				enterTypeCount++;
				lastTypeInfo = (TypeInfo) args[0];
			} else if ("exitType".equals(name)) { //$NON-NLS-1$
				exitTypeCount++;
			}
			if (Boolean.TYPE.equals(method.getReturnType())) {
				return Boolean.FALSE;
			}
			return null;
		}
	}
}
