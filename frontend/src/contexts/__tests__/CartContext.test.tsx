import { describe, it, expect } from 'vitest';
import { render, screen, act } from '@testing-library/react';
import { useContext } from 'react';
import { CartContext, CartProvider } from '../CartContext';
import type { Food } from '../../types';

const sampleFood: Food = {
  id: 1,
  name: 'Paneer Tikka',
  description: 'Char-grilled cottage cheese',
  basePrice: 280,
  discountPercent: 0,
  isVegetarian: true,
  isAvailable: true,
  preparationTimeMinutes: 20,
  category: {
    id: 1,
    name: 'Starters',
    sortOrder: 1,
  },
};

const TestCartConsumer = () => {
  const ctx = useContext(CartContext)!;
  return (
    <div>
      <span data-testid="count">{ctx.itemCount}</span>
      <span data-testid="subtotal">{ctx.subtotal}</span>
      <button onClick={() => ctx.addItem(sampleFood, 2)}>add</button>
      <button onClick={() => ctx.cart.items[0] && ctx.updateQuantity(ctx.cart.items[0].id, 3)}>update</button>
      <button onClick={() => ctx.cart.items[0] && ctx.removeItem(ctx.cart.items[0].id)}>remove</button>
      <button onClick={() => ctx.clearCart()}>clear</button>
    </div>
  );
};

describe('CartContext', () => {
  it('adds items, updates quantity, removes items, and clears cart', () => {
    render(
      <CartProvider>
        <TestCartConsumer />
      </CartProvider>
    );

    expect(screen.getByTestId('count').textContent).toBe('0');
    expect(screen.getByTestId('subtotal').textContent).toBe('0');

    act(() => {
      screen.getByText('add').click();
    });
    expect(screen.getByTestId('count').textContent).toBe('2');
    expect(screen.getByTestId('subtotal').textContent).toBe('560');

    act(() => {
      screen.getByText('update').click();
    });
    expect(screen.getByTestId('count').textContent).toBe('3');
    expect(screen.getByTestId('subtotal').textContent).toBe('840');

    act(() => {
      screen.getByText('remove').click();
    });
    expect(screen.getByTestId('count').textContent).toBe('0');

    act(() => {
      screen.getByText('add').click();
      screen.getByText('clear').click();
    });
    expect(screen.getByTestId('count').textContent).toBe('0');
  });
});
