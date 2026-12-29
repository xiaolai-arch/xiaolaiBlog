import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import ts from 'typescript'

async function importSource(name) {
  const source = await readFile(new URL(`../src/utils/${name}.ts`, import.meta.url), 'utf8')
  const { outputText } = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2020 } })
  return import(`data:text/javascript;base64,${Buffer.from(outputText).toString('base64')}`)
}

const { accountKey, accountScope, readStoredUser } = await importSource('accountStorage')
const { highlight } = await importSource('searchHighlight')

const storage = () => {
  const data = new Map()
  return { getItem: key => data.get(key) ?? null, setItem: (key, value) => data.set(key, value) }
}

test('private caches are isolated by account and never fall back to guest for malformed sessions', () => {
  const disk = storage()
  assert.equal(accountScope(disk), 'guest')
  disk.setItem('token', 'test')
  assert.equal(accountScope(disk), 'invalid-session')
  disk.setItem('user', JSON.stringify({ id: 7 }))
  const first = accountKey('leetcode:done', accountScope(disk))
  disk.setItem('user', JSON.stringify({ id: 8 }))
  assert.notEqual(first, accountKey('leetcode:done', accountScope(disk)))
})

test('highlight treats HTML and regex characters as plain text', () => {
  const text = '<img onerror=alert(1)> a+b A+B'
  const fragments = highlight(text, 'a+b')
  assert.equal(fragments.map(p => p.text).join(''), text)
  assert.deepEqual(fragments.filter(p => p.match).map(p => p.text), ['a+b', 'A+B'])
  assert.deepEqual(highlight(text, ''), [{ text, match: false }])
})

test('malformed stored users are treated as an empty session', () => {
  const disk = storage()
  disk.setItem('user', '{broken')
  assert.equal(readStoredUser(disk), null)
  disk.setItem('user', '[]')
  assert.equal(readStoredUser(disk), null)
  disk.setItem('user', JSON.stringify({ id: 9, role: 'admin' }))
  assert.deepEqual(readStoredUser(disk), { id: 9, role: 'admin' })
})
