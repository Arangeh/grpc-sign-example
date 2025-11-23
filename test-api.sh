#!/bin/bash

# SMS Signer Service API Test Script

BASE_URL="http://localhost:8080/api/v1/sms"

echo "=========================================="
echo "SMS Signer Service - API Testing Script"
echo "=========================================="
echo ""

# Color codes for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Test 1: Health Check
echo -e "${BLUE}Test 1: Health Check${NC}"
echo "GET ${BASE_URL}/health"
echo ""
curl -s -X GET "${BASE_URL}/health" | jq .
echo ""
echo ""

# Test 2: Sign SMS Payload
echo -e "${BLUE}Test 2: Sign SMS Payload${NC}"
echo "POST ${BASE_URL}/sign"
echo ""
SIGN_RESPONSE=$(curl -s -X POST "${BASE_URL}/sign" \
  -H "Content-Type: application/json" \
  -d '{
    "messageId": "msg-12345",
    "sender": "+1234567890",
    "recipient": "+0987654321",
    "content": "Hello! This is a test SMS message from the Signer Service.",
    "timestamp": 1699564800000,
    "priority": "NORMAL",
    "metadata": {
      "campaignId": "campaign-001",
      "userId": "user-123"
    }
  }')

echo "$SIGN_RESPONSE" | jq .
echo ""

# Extract signature for verification test
SIGNATURE=$(echo "$SIGN_RESPONSE" | jq -r '.signature')
echo -e "${GREEN}Signature extracted: ${SIGNATURE:0:50}...${NC}"
echo ""
echo ""

# Test 3: Verify Valid Signature
echo -e "${BLUE}Test 3: Verify Valid Signature${NC}"
echo "POST ${BASE_URL}/verify"
echo ""
curl -s -X POST "${BASE_URL}/verify" \
  -H "Content-Type: application/json" \
  -d "{
    \"payload\": {
      \"messageId\": \"msg-12345\",
      \"sender\": \"+1234567890\",
      \"recipient\": \"+0987654321\",
      \"content\": \"Hello! This is a test SMS message from the Signer Service.\",
      \"timestamp\": 1699564800000,
      \"priority\": \"NORMAL\",
      \"metadata\": {
        \"campaignId\": \"campaign-001\",
        \"userId\": \"user-123\"
      }
    },
    \"messageSignature\": \"$SIGNATURE\"
  }" | jq .
echo ""
echo ""

# Test 4: Verify Invalid Signature (tampered content)
echo -e "${BLUE}Test 4: Verify Invalid Signature (tampered content)${NC}"
echo "POST ${BASE_URL}/verify"
echo ""
curl -s -X POST "${BASE_URL}/verify" \
  -H "Content-Type: application/json" \
  -d "{
    \"payload\": {
      \"messageId\": \"msg-12345\",
      \"sender\": \"+1234567890\",
      \"recipient\": \"+0987654321\",
      \"content\": \"TAMPERED MESSAGE - This content was modified!\",
      \"timestamp\": 1699564800000,
      \"priority\": \"NORMAL\",
      \"metadata\": {
        \"campaignId\": \"campaign-001\",
        \"userId\": \"user-123\"
      }
    },
    \"messageSignature\": \"$SIGNATURE\"
  }" | jq .
echo ""
echo ""

echo -e "${GREEN}=========================================="
echo "All tests completed!"
echo "==========================================${NC}"
