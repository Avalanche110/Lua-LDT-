/*******************************************************************************
 * Copyright (c) 2011 Sierra Wireless and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/eplv10.html
 *
 * Contributors:
 *     Sierra Wireless  initial API and implementation
 *******************************************************************************/
package org.eclipse.koneki.ldt.core.internal.ast.parser;

import java.util.List;

import org.eclipse.dltk.ast.ASTNode;
import org.eclipse.dltk.ast.declarations.Declaration;
import org.eclipse.dltk.compiler.IElementRequestor;
import org.eclipse.dltk.compiler.IElementRequestor.FieldInfo;
import org.eclipse.dltk.compiler.IElementRequestor.MethodInfo;
import org.eclipse.dltk.compiler.IElementRequestor.TypeInfo;
import org.eclipse.dltk.compiler.ISourceElementRequestor;
import org.eclipse.dltk.compiler.SourceElementRequestVisitor;
import org.eclipse.koneki.ldt.core.internal.ast.models.LuaASTUtils;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.ExternalTypeRef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.FunctionTypeDef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.InternalTypeRef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.Item;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.LuaFileAPI;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.Parameter;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.PrimitiveTypeRef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.RecordTypeDef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.TypeRef;
import org.eclipse.koneki.ldt.core.internal.ast.models.api.TypeDef;
import org.eclipse.koneki.ldt.core.internal.ast.models.file.Block;

/**
 * traverse the Lua AST of a file to extract the DLTK model.
 */
public class LuaSourceElementRequestorVisitor extends SourceElementRequestVisitor {
	private LuaFileAPI luafileapi = null;
	private Block firstBlock = null;

	public LuaSourceElementRequestorVisitor(ISourceElementRequestor requesor) {
		super(requesor);
	}

	/**
	 * @see org.eclipse.dltk.ast.ASTVisitor#visit(org.eclipse.dltk.ast.ASTNode)
	 */
	@Override
	public boolean visit(ASTNode s) throws Exception {
		if (s instanceof Item)
			return visit((Item) s);
		else if (s instanceof RecordTypeDef)
			return visit((RecordTypeDef) s);
		else if (s instanceof LuaFileAPI)
			return visit((LuaFileAPI) s);
		else if (s instanceof Block)
			return visit((Block) s);
		return super.visit(s);
	}

	/**
	 * @see org.eclipse.dltk.ast.ASTVisitor#visit(org.eclipse.dltk.ast.ASTNode)
	 */
	@Override
	public boolean endvisit(ASTNode s) throws Exception {
		if (s instanceof RecordTypeDef)
			return endvisit((RecordTypeDef) s);
		else if (s instanceof LuaFileAPI)
			return endvisit((LuaFileAPI) s);
		return super.endvisit(s);
	}

	public boolean visit(LuaFileAPI luaAPI) throws Exception {
		if (luaAPI == null) {
			return false;
		}
		luafileapi = luaAPI;
		return true;
	}

	public boolean endvisit(LuaFileAPI luaAPI) throws Exception {
		// HACK we need the lua fileapi when we traverse the internal content
		// so we do no set it to null at end visiting anymore.
		// see LuaSourceRoot.LuaFile.traverse(ASTVisitor)
		// luafileapi = null;
		return true;
	}

	public boolean visit(Block block) throws Exception {
		if (block == null) {
			return false;
		}
		if (firstBlock == null) {
			firstBlock = block;
			return true;
		}
		return false;
	}

	public boolean visit(Item item) throws Exception {
		if (this.fRequestor == null || !hasName(item)) {
			return false;
		}
		// an item could be transform in a method or a field
		TypeDef resolvedType = resolveTypeLocaly(item);
		final int nameStart = sourceStart(item);
		final int sourceEnd = sourceEnd(item, nameStart);

		if (resolvedType instanceof FunctionTypeDef) {
			// we manage a METHOD
			MethodInfo methodInfo = new ISourceElementRequestor.MethodInfo();
			FunctionTypeDef funtionTypeDef = (FunctionTypeDef) resolvedType;

			// extract parameters
			List<Parameter> params = funtionTypeDef.getParameters();
			String[] parametersName = new String[params.size()];
			for (int i = 0; i < params.size(); i++) {
				Parameter param = (Parameter) params.get(i);
				parametersName[i] = param == null || param.getName() == null ? "" : param.getName(); //$NON-NLS-1$
			}

			// set METHOD information
			methodInfo.name = item.getName();
			methodInfo.parameterNames = parametersName;
			methodInfo.nameSourceStart = nameStart;
			methodInfo.nameSourceEnd = nameEnd(sourceEnd, nameStart);
			methodInfo.declarationStart = nameStart;

			// calculate modifiers
			methodInfo.modifiers = getItemModifiers(item);

			// store method info
			this.fRequestor.enterMethod(methodInfo);
			this.fRequestor.exitMethod(sourceEnd);
			return true;
		} else {
			// we manage a FIELD
			FieldInfo fieldinfo = new IElementRequestor.FieldInfo();

			// set FIELD information
			fieldinfo.name = item.getName();
			fieldinfo.nameSourceStart = nameStart;
			fieldinfo.nameSourceEnd = nameEnd(sourceEnd, nameStart);
			fieldinfo.declarationStart = nameStart;

			// calculate modifiers
			fieldinfo.modifiers = getItemModifiers(item);

			// calculate type
			fieldinfo.type = getReadableType(item);

			// store field info
			this.fRequestor.enterField(fieldinfo);
			this.fRequestor.exitField(sourceEnd);
			return true;
		}
	}

	public boolean visit(RecordTypeDef type) throws Exception {
		if (this.fRequestor == null || !hasName(type)) {
			return false;
		}
		// create type
		RecordTypeDef recordtype = (RecordTypeDef) type;
		final int nameStart = sourceStart(type);
		final int sourceEnd = sourceEnd(type, nameStart);

		// set TYPE Information
		TypeInfo typeinfo = new IElementRequestor.TypeInfo();
		typeinfo.name = recordtype.getName();
		typeinfo.declarationStart = nameStart;
		typeinfo.nameSourceStart = nameStart;
		typeinfo.nameSourceEnd = nameEnd(sourceEnd, nameStart);

		// calculate modifiers
		typeinfo.modifiers = getTypeModifiers(recordtype);

		this.fRequestor.enterType(typeinfo);
		return true;
	}

	public boolean endvisit(RecordTypeDef type) throws Exception {
		if (this.fRequestor == null || !hasName(type)) {
			return false;
		}
		int declarationEnd = sourceEnd(type, sourceStart(type));
		this.fRequestor.exitType(declarationEnd);
		// this.currentRecord = null;
		return true;
	}

	private boolean hasName(final Item item) {
		return item != null && item.getName() != null && item.getName().length() > 0;
	}

	private boolean hasName(final RecordTypeDef type) {
		return type != null && type.getName() != null && type.getName().length() > 0;
	}

	private TypeDef resolveTypeLocaly(final Item item) {
		try {
			return LuaASTUtils.resolveTypeLocaly(luafileapi, item);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private int getItemModifiers(final Item item) {
		int modifiers = 0;
		if (LuaASTUtils.isLocal(item)) {
			modifiers |= Declaration.AccPrivate;
		} else if (luafileapi != null && LuaASTUtils.isModuleTypeField(luafileapi, item)) {
			modifiers |= Declaration.AccModule;
		} else if (LuaASTUtils.isGlobal(item) || LuaASTUtils.isTypeField(item)) {
			modifiers |= Declaration.AccPublic;
		}
		return modifiers;
	}

	private int getTypeModifiers(final RecordTypeDef recordtype) {
		if (luafileapi != null && LuaASTUtils.isModule(luafileapi, recordtype)) {
			return Declaration.AccModule;
		}
		return Declaration.AccPublic;
	}

	private String getReadableType(final Item item) {
		TypeRef type = item.getType();
		if (!(type instanceof PrimitiveTypeRef || type instanceof InternalTypeRef || type instanceof ExternalTypeRef)) {
			return null;
		}
		try {
			return type.toReadableString();
		} catch (RuntimeException e) {
			return null;
		}
	}

	private int sourceStart(final ASTNode node) {
		return Math.max(0, node.sourceStart());
	}

	private int sourceEnd(final ASTNode node, final int sourceStart) {
		return Math.max(sourceStart, node.sourceEnd());
	}

	private int nameEnd(final int sourceEnd, final int sourceStart) {
		return Math.max(sourceStart, sourceEnd - 1);
	}
}
