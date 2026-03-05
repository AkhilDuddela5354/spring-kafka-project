#!/usr/bin/env bash
# Scenario: create order and show how services talk via Kafka (inventory + fraud → approve).
set -e
API="${API_URL:-http://localhost:8080}"

echo "=== Scenario: Order → Inventory & Fraud (Kafka) → Approve ==="
echo "API: $API"
echo ""

# Create order: productId 1 (exists, stock 100), quantity 2, amount 2000 (< 50k)
echo "1. Creating order (productId=1, quantity=2, amount=2000)..."
RESP=$(curl -s -X POST "$API/orders" \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2,"amount":2000}')
echo "$RESP" | jq .
ORDER_ID=$(echo "$RESP" | jq -r '.id')
if [ "$ORDER_ID" = "null" ] || [ -z "$ORDER_ID" ]; then
  echo "Failed to create order."
  exit 1
fi
echo "   Order ID: $ORDER_ID"
echo ""

# Poll until status is not PENDING
echo "2. Waiting for Inventory + Fraud results (Kafka)..."
for i in {1..15}; do
  ORDER=$(curl -s "$API/orders/$ORDER_ID")
  STATUS=$(echo "$ORDER" | jq -r '.status')
  echo "   Poll $i: status=$STATUS"
  if [ "$STATUS" != "PENDING" ]; then
    break
  fi
  sleep 2
done
echo ""

echo "3. Order:"
curl -s "$API/orders/$ORDER_ID" | jq .
echo ""

echo "4. Event flow (services talking via Kafka):"
curl -s "$API/orders/$ORDER_ID/flow" | jq .
echo ""
echo "=== Done. Check Inventory/Fraud results and steps above. ==="
