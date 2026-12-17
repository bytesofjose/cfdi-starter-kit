import { test } from 'node:test';
import assert from 'node:assert/strict';
import { emptyItem, lineTotal, computeTotal, describeItems } from '../src/items.js';

test('emptyItem starts blank with cantidad 1', () => {
  assert.deepEqual(emptyItem(), { descripcion: '', cantidad: 1, precio: '' });
});

test('computeTotal of no items is 0', () => {
  assert.equal(computeTotal([]), 0);
});

test('computeTotal sums cantidad by precio per line', () => {
  const items = [
    { descripcion: 'Tornillo', cantidad: 2, precio: 10.5 },
    { descripcion: 'Tuerca', cantidad: 1, precio: 3 }
  ];
  assert.equal(computeTotal(items), 24);
});

test('computeTotal rounds float noise to 2dp', () => {
  assert.equal(computeTotal([{ descripcion: 'X', cantidad: 3, precio: 0.1 }]), 0.3);
});

test('lineTotal treats non-numeric input as 0', () => {
  assert.equal(lineTotal({ descripcion: 'X', cantidad: '', precio: 'abc' }), 0);
});

test('describeItems joins descripcion by cantidad', () => {
  const items = [
    { descripcion: 'Tornillo', cantidad: 2, precio: 10.5 },
    { descripcion: 'Tuerca', cantidad: 1, precio: 3 }
  ];
  assert.equal(describeItems(items), 'Tornillo x2, Tuerca x1');
});

test('describeItems skips blank rows and defaults cantidad to 1', () => {
  const items = [
    { descripcion: '  ', cantidad: 5, precio: 1 },
    { descripcion: 'Clavo', cantidad: '', precio: 1 }
  ];
  assert.equal(describeItems(items), 'Clavo x1');
});

test('describeItems of no items is empty string', () => {
  assert.equal(describeItems([]), '');
});
