import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Button } from '../Button';

describe('Button', () => {
  it('renders children and handles click events', async () => {
    const user = userEvent.setup();
    const onClick = vi.fn();

    render(<Button onClick={onClick}>Order Now</Button>);

    const button = screen.getByRole('button', { name: /order now/i });
    expect(button).toBeEnabled();

    await user.click(button);
    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it('disables the button when isLoading is true', () => {
    render(<Button isLoading>Submitting</Button>);
    expect(screen.getByRole('button', { name: /submitting/i })).toBeDisabled();
  });
});
