# GIS Pipeline Length Autofill Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build frontend autofill for pipeline `totalLength` from selected start and end pipeline node coordinates while preserving user manual edits.

**Architecture:** Add a small, testable pipeline length utility in the pipeline module, then wire `pipeline-modal.vue` to pass event callbacks into `modalSchema`. The modal owns node selection state and the manual override flag; `data.tsx` stays responsible for field schema only.

**Tech Stack:** Vue 3, TypeScript, Vite, antdv-next native GIS form, Vitest, pnpm 11.

## Global Constraints

- Frontend repository root is `../nanda-gis-web`.
- Do not add backend fields or change `/gis/pipeline` API payload shape.
- Do not import the full GIS map page or `src/components/map`.
- Use existing `GisRelationSelector`, `GisNativeForm`, and native antdv-next form patterns.
- Calculated `totalLength` uses meters and is rounded to 2 decimal places.
- Invalid or missing coordinates must not overwrite an existing `totalLength`.

---

## File Structure

- Create `../nanda-gis-web/src/views/gisControl/pipeline/length.ts`
  - Owns coordinate validation and Haversine distance calculation.
- Modify `../nanda-gis-web/src/views/gisControl/pipeline/data.tsx`
  - Changes `modalSchema` to accept callbacks and wires `componentProps.onChange`.
- Modify `../nanda-gis-web/src/views/gisControl/pipeline/pipeline-modal.vue`
  - Owns selected endpoint nodes, user manual override state, and calls the utility.
- Modify `../nanda-gis-web/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`
  - Adds tests for utility behavior and schema callback wiring.

### Task 1: Add Pipeline Length Utility

**Files:**
- Create: `../nanda-gis-web/src/views/gisControl/pipeline/length.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`

**Interfaces:**
- Consumes: `GisPipelineNodeVO` from `@/api/gis/pipeline-node/model`
- Produces:
  - `export interface PipelineLengthPoint { longitude?: null | number | string; latitude?: null | number | string }`
  - `export function calculatePipelineLengthMeters(start?: null | PipelineLengthPoint, end?: null | PipelineLengthPoint): number | undefined`

- [ ] **Step 1: Write failing utility tests**

Append these imports and tests to `src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`:

```ts
import { calculatePipelineLengthMeters } from '../length';

describe('GIS pipeline length calculation', () => {
  it('calculates endpoint distance in meters rounded to 2 decimals', () => {
    expect(
      calculatePipelineLengthMeters(
        { latitude: 31.2304, longitude: 121.4737 },
        { latitude: 31.2314, longitude: 121.4747 },
      ),
    ).toBe(146.3);
  });

  it('skips calculation when either endpoint coordinate is invalid', () => {
    expect(
      calculatePipelineLengthMeters(
        { latitude: 31.2304, longitude: 121.4737 },
        { latitude: undefined, longitude: 121.4747 },
      ),
    ).toBeUndefined();

    expect(
      calculatePipelineLengthMeters(
        { latitude: 31.2304, longitude: Number.NaN },
        { latitude: 31.2314, longitude: 121.4747 },
      ),
    ).toBeUndefined();
  });
});
```

- [ ] **Step 2: Run the focused test and verify it fails**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: FAIL with an import resolution error for `../length`.

- [ ] **Step 3: Create the utility**

Create `src/views/gisControl/pipeline/length.ts`:

```ts
export interface PipelineLengthPoint {
  latitude?: null | number | string;
  longitude?: null | number | string;
}

const EARTH_RADIUS_METERS = 6_371_000;

function toFiniteNumber(value: null | number | string | undefined) {
  if (value === null || value === undefined || value === '') {
    return undefined;
  }
  const numericValue = Number(value);
  return Number.isFinite(numericValue) ? numericValue : undefined;
}

function toRadians(value: number) {
  return (value * Math.PI) / 180;
}

export function calculatePipelineLengthMeters(
  start?: null | PipelineLengthPoint,
  end?: null | PipelineLengthPoint,
) {
  const startLongitude = toFiniteNumber(start?.longitude);
  const startLatitude = toFiniteNumber(start?.latitude);
  const endLongitude = toFiniteNumber(end?.longitude);
  const endLatitude = toFiniteNumber(end?.latitude);

  if (
    startLongitude === undefined ||
    startLatitude === undefined ||
    endLongitude === undefined ||
    endLatitude === undefined
  ) {
    return undefined;
  }

  const startLatitudeRadians = toRadians(startLatitude);
  const endLatitudeRadians = toRadians(endLatitude);
  const latitudeDelta = toRadians(endLatitude - startLatitude);
  const longitudeDelta = toRadians(endLongitude - startLongitude);
  const halfChordLength =
    Math.sin(latitudeDelta / 2) ** 2 +
    Math.cos(startLatitudeRadians) *
      Math.cos(endLatitudeRadians) *
      Math.sin(longitudeDelta / 2) ** 2;
  const angularDistance =
    2 * Math.atan2(Math.sqrt(halfChordLength), Math.sqrt(1 - halfChordLength));

  return Math.round(EARTH_RADIUS_METERS * angularDistance * 100) / 100;
}
```

- [ ] **Step 4: Run the focused test and verify it passes**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: PASS for the existing pipeline schema tests and the new length calculation tests.

- [ ] **Step 5: Commit the utility**

Run from `../nanda-gis-web`:

```bash
git add src/views/gisControl/pipeline/length.ts src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
git commit -m "feat: add pipeline length calculation"
```

### Task 2: Wire Pipeline Modal Autofill Behavior

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/data.tsx`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/pipeline-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`

**Interfaces:**
- Consumes: `calculatePipelineLengthMeters(start, end): number | undefined`
- Produces:
  - `export interface PipelineModalSchemaHandlers`
  - `export const modalSchema: (handlers?: PipelineModalSchemaHandlers) => GisNativeFormField[]`
  - Modal handlers `handleStartNodeChange`, `handleEndNodeChange`, `handleTotalLengthChange`

- [ ] **Step 1: Write failing schema and modal source tests**

Update the import in `src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`:

```ts
import { columns, modalSchema } from '../data';
```

Append these tests:

```ts
describe('GIS pipeline length autofill schema wiring', () => {
  it('wires endpoint selectors and total length field callbacks', () => {
    const handlers = {
      onEndNodeChange: vi.fn(),
      onStartNodeChange: vi.fn(),
      onTotalLengthChange: vi.fn(),
    };
    const schema = modalSchema(handlers);

    expect(
      schema.find((item) => item.fieldName === 'startNodeId')?.componentProps,
    ).toMatchObject({
      onChange: handlers.onStartNodeChange,
      target: 'pipelineNode',
    });
    expect(
      schema.find((item) => item.fieldName === 'endNodeId')?.componentProps,
    ).toMatchObject({
      onChange: handlers.onEndNodeChange,
      target: 'pipelineNode',
    });
    expect(
      schema.find((item) => item.fieldName === 'totalLength')?.componentProps,
    ).toMatchObject({
      onChange: handlers.onTotalLengthChange,
    });
  });
});
```

Append the source-guard test:

```ts
describe('GIS pipeline modal length autofill source', () => {
  it('contains endpoint change handlers and manual override handling', () => {
    const source = readFileSync(
      resolve(__dirname, '../pipeline-modal.vue'),
      'utf8',
    );

    expect(source).toContain('handleStartNodeChange');
    expect(source).toContain('handleEndNodeChange');
    expect(source).toContain('handleTotalLengthChange');
    expect(source).toContain('calculatePipelineLengthMeters');
    expect(source).toContain('isTotalLengthManual');
  });
});
```

Also add the required imports at the top of the test file:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
```

- [ ] **Step 2: Run the focused test and verify it fails**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: FAIL because `modalSchema` does not accept handlers and `pipeline-modal.vue` does not contain the new handlers.

- [ ] **Step 3: Update schema callback interface**

Modify `src/views/gisControl/pipeline/data.tsx` so the top imports include the shared relation row type:

```ts
import type { GisRelationRow } from '../_shared/relation-selector';
import type {
  GisNativeFormField,
  GisNativeFormSchemaGetter,
} from '../_shared/native-form';
import type { VxeGridProps } from 'vxe-table';
```

Add this interface before `querySchema`:

```ts
export interface PipelineModalSchemaHandlers {
  onEndNodeChange?: (row: GisRelationRow | undefined) => void;
  onStartNodeChange?: (row: GisRelationRow | undefined) => void;
  onTotalLengthChange?: () => void;
}
```

Change the `modalSchema` declaration:

```ts
export const modalSchema = (
  handlers: PipelineModalSchemaHandlers = {},
): GisNativeFormField[] => [
```

Replace the three affected field entries with:

```ts
  {
    component: 'GisRelationSelector',
    componentProps: {
      onChange: handlers.onStartNodeChange,
      target: 'pipelineNode',
    },
    fieldName: 'startNodeId',
    label: '起点节点',
    rules: 'selectRequired',
  },
  {
    component: 'GisRelationSelector',
    componentProps: {
      onChange: handlers.onEndNodeChange,
      target: 'pipelineNode',
    },
    fieldName: 'endNodeId',
    label: '终点节点',
    rules: 'selectRequired',
  },
  {
    component: 'InputNumber',
    componentProps: { onChange: handlers.onTotalLengthChange },
    fieldName: 'totalLength',
    label: '总长度',
  },
```

- [ ] **Step 4: Wire modal behavior**

Modify `src/views/gisControl/pipeline/pipeline-modal.vue` imports:

```ts
import type { GisPipelineNodeVO } from '@/api/gis/pipeline-node/model';
import type { GisPipelineVO } from '@/api/gis/pipeline/model';
import type { GisNativeFormApi } from '../_shared/native-form';
import type { GisRelationRow } from '../_shared/relation-selector';
```

Add the utility import:

```ts
import { calculatePipelineLengthMeters } from './length';
```

Add these refs after `formApi`:

```ts
const startNode = ref<GisPipelineNodeVO>();
const endNode = ref<GisPipelineNodeVO>();
const isTotalLengthManual = ref(false);
const isSettingCalculatedLength = ref(false);
```

Add these functions before `handleConfirm`:

```ts
function asPipelineNode(row: GisRelationRow | undefined) {
  return row as GisPipelineNodeVO | undefined;
}

async function refreshCalculatedLength() {
  if (isTotalLengthManual.value) {
    return;
  }
  const length = calculatePipelineLengthMeters(startNode.value, endNode.value);
  if (length === undefined) {
    return;
  }
  isSettingCalculatedLength.value = true;
  try {
    await formApi.setFieldValue('totalLength', length, false);
  } finally {
    isSettingCalculatedLength.value = false;
  }
}

function handleStartNodeChange(row: GisRelationRow | undefined) {
  startNode.value = asPipelineNode(row);
  isTotalLengthManual.value = false;
  void refreshCalculatedLength();
}

function handleEndNodeChange(row: GisRelationRow | undefined) {
  endNode.value = asPipelineNode(row);
  isTotalLengthManual.value = false;
  void refreshCalculatedLength();
}

function handleTotalLengthChange() {
  if (!isSettingCalculatedLength.value) {
    isTotalLengthManual.value = true;
  }
}
```

Change the edit data loading block inside `onOpenChange`:

```ts
    if (data.id) {
      const detail = (await pipelineInfo(data.id)) as GisPipelineVO;
      await formApi.setValues(detail);
      startNode.value = detail.startNode ?? undefined;
      endNode.value = detail.endNode ?? undefined;
    }
```

Change `handleClosed` to reset state:

```ts
async function handleClosed() {
  await formApi.resetForm();
  startNode.value = undefined;
  endNode.value = undefined;
  isTotalLengthManual.value = false;
  isSettingCalculatedLength.value = false;
  resetGisBusinessCodeField(formApi, gisBusinessCodePreviewConfigs.pipeline);
  resetInitialized();
}
```

Change the template schema binding:

```vue
      :schema="
        modalSchema({
          onEndNodeChange: handleEndNodeChange,
          onStartNodeChange: handleStartNodeChange,
          onTotalLengthChange: handleTotalLengthChange,
        })
      "
```

- [ ] **Step 5: Run the focused test and verify it passes**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit modal behavior**

Run from `../nanda-gis-web`:

```bash
git add src/views/gisControl/pipeline/data.tsx src/views/gisControl/pipeline/pipeline-modal.vue src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
git commit -m "feat: autofill pipeline length from endpoints"
```

### Task 3: Final Verification

**Files:**
- Verify: `../nanda-gis-web/src/views/gisControl/pipeline/length.ts`
- Verify: `../nanda-gis-web/src/views/gisControl/pipeline/data.tsx`
- Verify: `../nanda-gis-web/src/views/gisControl/pipeline/pipeline-modal.vue`
- Verify: `../nanda-gis-web/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`

**Interfaces:**
- Consumes: completed Task 1 and Task 2 outputs.
- Produces: verified working implementation.

- [ ] **Step 1: Run focused unit test**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: PASS.

- [ ] **Step 2: Run typecheck**

Run from `../nanda-gis-web`:

```bash
pnpm typecheck
```

Expected: PASS.

- [ ] **Step 3: Inspect diff**

Run from `../nanda-gis-web`:

```bash
git diff --stat HEAD~2..HEAD
git diff -- src/views/gisControl/pipeline
```

Expected:
- Diff includes only pipeline module files and tests.
- No imports from `src/components/map` or `gisControl/home`.
- `totalLength` remains the submitted field name.

- [ ] **Step 4: Commit any verification-only fixes**

Only if Step 1 or Step 2 required changes, run from `../nanda-gis-web`:

```bash
git add src/views/gisControl/pipeline
git commit -m "fix: verify pipeline length autofill"
```

Expected: commit is created only when verification caused source changes.
