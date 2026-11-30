from decimal import Decimal

import httpx

from app.parts_pricing import PartsPricingClient


def test_dealer_net_price_parses_amount():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/v1/parts/PN-1048830-02/price"
        assert request.url.params["priceType"] == "DEALER_NET"
        return httpx.Response(200, json={"partNumber": "PN-1048830-02", "amountUsd": 598.15})

    client = PartsPricingClient(base_url="https://parts-pricing.test", transport=httpx.MockTransport(handler))
    assert client.dealer_net_price("PN-1048830-02") == Decimal("598.15")
