# Business Code Rule Page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the system business code rule configuration page in `nanda-gis-web`.

**Architecture:** Use the existing system management pattern: a VXE list page plus an antdv-next drawer for add/edit. The drawer owns rule form state, dynamic segment state, segment-specific validation, and preview calls through `businessCodeRulePreview`.

**Tech Stack:** Vue 3, TypeScript, Vite, antdv-next, VXE Table, alova APIs, Vitest.

## Global Constraints

- Frontend repository root is `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`.
- Menu component path is `system/business-code-rule/index`.
- Use existing API module `src/api/system/business-code-rule`.
- Keep native antdv-next form/table patterns; do not use removed Vben form or VXE adapter patterns.
- Permission codes are `system:businessCodeRule:list`, `query`, `add`, `edit`, `remove`, `export`, and `status`.
- Default page language is Chinese.

---

### Task 1: Add Page Contract Test

**Files:**
- Create: `src/views/system/business-code-rule/__tests__/business-code-rule-page.test.ts`

**Interfaces:**
- Consumes: planned files under `src/views/system/business-code-rule`.
- Produces: a source-level regression test for route component, permissions, segment defaults, preview payload, and random segment guard.

- [ ] **Step 1: Write the failing test**

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const moduleDir = resolve(__dirname, '..');

function read(relativePath: string) {
  return readFileSync(resolve(moduleDir, relativePath), 'utf8');
}

describe('business code rule page contract', () => {
  it('exposes the system page and guarded list actions', () => {
    const source = read('index.vue');

    expect(source).toContain('businessCodeRuleList');
    expect(source).toContain('businessCodeRuleStatus');
    expect(source).toContain("system:businessCodeRule:add");
    expect(source).toContain("system:businessCodeRule:edit");
    expect(source).toContain("system:businessCodeRule:remove");
    expect(source).toContain("system:businessCodeRule:export");
    expect(source).toContain("system:businessCodeRule:status");
    expect(source).toContain("id: 'system-business-code-rule-index'");
  });

  it('keeps one default segment and validates random segment uniqueness', () => {
    const source = read('business-code-rule-drawer.vue');

    expect(source).toContain('segmentOrder: 1');
    expect(source).toContain("segmentType: 'CONSTANT'");
    expect(source).toContain('编码一段');
    expect(source).toContain('随机码段只能配置一个');
  });

  it('calls preview with current draft rule and business fields', () => {
    const source = read('business-code-rule-drawer.vue');

    expect(source).toContain('businessCodeRulePreview');
    expect(source).toContain('rule: buildSubmitData()');
    expect(source).toContain('fieldValues: buildPreviewFieldValues()');
    expect(source).toContain('编码示例');
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pnpm exec vitest run --dom src/views/system/business-code-rule/__tests__/business-code-rule-page.test.ts`

Expected: FAIL because `index.vue` and `business-code-rule-drawer.vue` do not exist yet.

### Task 2: Implement Business Code Rule Page

**Files:**
- Create: `src/views/system/business-code-rule/index.vue`
- Create: `src/views/system/business-code-rule/business-code-rule-drawer.vue`
- Create: `src/views/system/business-code-rule/business-code-rule-search.vue`
- Create: `src/views/system/business-code-rule/data.tsx`

**Interfaces:**
- Consumes: `businessCodeRuleList`, `businessCodeRuleInfo`, `businessCodeRuleAdd`, `businessCodeRuleUpdate`, `businessCodeRuleRemove`, `businessCodeRuleExport`, `businessCodeRuleStatus`, `businessCodeRulePreview`.
- Produces: route component `system/business-code-rule/index` for backend dynamic menu.

- [ ] **Step 1: Implement search form**

Create a compact search form with `businessType`, `ruleCode`, `ruleName`, and `status`, emitting `submit` and `reset`.

- [ ] **Step 2: Implement columns**

Create VXE columns for checkbox, business type, rule code, rule name, separator, yes/no fields, status slot, update time, and actions.

- [ ] **Step 3: Implement list page**

Use `<Page :auto-content-height="true">`, `VxeGrid`, `Spin`, `useTableQuery`, `useVbenDrawer`, export, batch delete, row delete, status switch, and row edit.

- [ ] **Step 4: Implement drawer form**

Use antdv-next `Form`, `FormItem`, `Select`, `Input`, `InputNumber`, `RadioGroup`, `Switch`, and `Textarea`. Provide defaults, detail loading, close diff guard, submit clone, segment reorder, one-random validation, and preview button.

- [ ] **Step 5: Run focused test**

Run: `pnpm exec vitest run --dom src/views/system/business-code-rule/__tests__/business-code-rule-page.test.ts`

Expected: PASS.

### Task 3: Verify Type Contract

**Files:**
- Modify only if typecheck reports local business-code-rule issues.

**Interfaces:**
- Consumes: completed page files from Task 2.
- Produces: type-level confidence for the new page and API usage.

- [ ] **Step 1: Run typecheck**

Run: `pnpm typecheck`

Expected: either PASS, or fail only on known unrelated baseline issues. Any new business-code-rule type errors must be fixed.
