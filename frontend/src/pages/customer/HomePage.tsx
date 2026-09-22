import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '../../components/ui';

export const HomePage: React.FC = () => {
  return (
    <div className="flex flex-col items-center justify-center min-h-[60vh] text-center">
      <h1 className="text-4xl md:text-6xl font-bold text-primary mb-6">Welcome to Dalchini</h1>
      <p className="text-xl text-text-secondary mb-8 max-w-2xl">
        Experience the authentic taste of premium cuisine, delivered right to your doorstep or ready for pickup.
      </p>
      <Link to="/menu">
        <Button size="lg">Explore Menu</Button>
      </Link>
    </div>
  );
};
