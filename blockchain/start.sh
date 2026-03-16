#!/bin/sh
set -e

echo "Starting Hardhat node in background..."
npx hardhat node --hostname 0.0.0.0 &
NODE_PID=$!

echo "Waiting for node to be ready..."
until npx hardhat --version > /dev/null 2>&1 && \
  wget -qO- --post-data='{"jsonrpc":"2.0","method":"eth_blockNumber","params":[],"id":1}' \
  --header='Content-Type: application/json' \
  http://localhost:8545 > /dev/null 2>&1; do
  sleep 1
done

echo "Deploying contracts..."
npx hardhat run scripts/deploy.js --network localhost

echo "Contracts deployed. Hardhat node running (PID $NODE_PID)..."
wait $NODE_PID
