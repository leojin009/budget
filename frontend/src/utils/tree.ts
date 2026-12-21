export type TreeNode<T> = T & { children: TreeNode<T>[] }

/** 扁平列表转树（parentId 为 0 或缺失视为根；父不存在时挂到根） */
export function listToTree<T extends { id?: number; parentId?: number | null; sortOrder?: number }>(
  items: T[],
  rootParentId = 0
): TreeNode<T>[] {
  const map = new Map<number, TreeNode<T>>()
  for (const item of items) {
    if (item.id == null) continue
    map.set(item.id, { ...item, children: [] })
  }
  const roots: TreeNode<T>[] = []
  for (const item of items) {
    if (item.id == null) continue
    const node = map.get(item.id)!
    const pid = item.parentId ?? rootParentId
    if (pid === rootParentId || !map.has(pid)) {
      roots.push(node)
    } else {
      map.get(pid)!.children.push(node)
    }
  }
  const sortFn = (a: TreeNode<T>, b: TreeNode<T>) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0)
  const walk = (nodes: TreeNode<T>[]) => {
    nodes.sort(sortFn)
    for (const n of nodes) {
      if (n.children.length) walk(n.children)
    }
  }
  walk(roots)
  return roots
}

/** 根据条件过滤扁平节点，并保留匹配项的所有上级（用于树形表格搜索） */
export function filterFlatWithAncestors<T extends { id?: number; parentId?: number | null }>(
  flat: T[],
  match: (row: T) => boolean
): T[] {
  const byId = new Map<number, T>()
  for (const row of flat) {
    if (row.id != null) byId.set(row.id, row)
  }
  const keep = new Set<number>()
  for (const row of flat) {
    if (row.id != null && match(row)) keep.add(row.id)
  }
  for (const id of [...keep]) {
    let cur = byId.get(id)
    while (cur?.parentId != null && cur.parentId !== 0) {
      const p = cur.parentId
      if (keep.has(p)) break
      keep.add(p)
      cur = byId.get(p)
    }
  }
  return flat.filter((r) => r.id != null && keep.has(r.id))
}

/** 排除某节点及其所有后代（用于选择上级时避免选自身子树） */
export function excludeSubtreeIds<T extends { id?: number; parentId?: number | null }>(
  flat: T[],
  excludeRootId: number | undefined
): T[] {
  if (excludeRootId == null) return flat
  const childrenByParent = new Map<number, number[]>()
  for (const d of flat) {
    if (d.id == null) continue
    const pid = d.parentId ?? 0
    if (!childrenByParent.has(pid)) childrenByParent.set(pid, [])
    childrenByParent.get(pid)!.push(d.id)
  }
  const drop = new Set<number>()
  const stack = [excludeRootId]
  while (stack.length) {
    const id = stack.pop()!
    drop.add(id)
    for (const c of childrenByParent.get(id) ?? []) stack.push(c)
  }
  return flat.filter((d) => d.id != null && !drop.has(d.id))
}

/** 树节点中非叶子不可选（末级科目填报） */
export function disableNonLeafNodes<T extends { id?: number; children?: TreeNode<T>[] }>(
  nodes: TreeNode<T>[]
): (TreeNode<T> & { disabled?: boolean })[] {
  return nodes.map((n) => {
    const hasChildren = !!(n.children && n.children.length > 0)
    return {
      ...n,
      disabled: hasChildren,
      children: hasChildren && n.children ? disableNonLeafNodes(n.children) : [],
    }
  })
}

/** 无下级科目的叶子节点（预算填报等场景只选末级科目） */
export function leafSubjectsOnly<T extends { id?: number; parentId?: number | null }>(flat: T[]): T[] {
  const hasChild = new Set<number>()
  for (const s of flat) {
    if (s.parentId) hasChild.add(s.parentId)
  }
  return flat.filter((s) => s.id != null && !hasChild.has(s.id))
}
