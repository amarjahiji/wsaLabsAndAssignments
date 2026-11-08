package com.webstore.service;

import com.webstore.domain.Client;
import com.webstore.dto.ClientRequest;
import com.webstore.dto.ClientResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.ClientRepository;
import com.webstore.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository clientRepository;
    private final CurrentUser currentUser;

    public ClientService(ClientRepository clientRepository, CurrentUser currentUser) {
        this.clientRepository = clientRepository;
        this.currentUser = currentUser;
    }

    public List<ClientResponse> search(String q) {
        String term = q == null || q.isBlank() ? null : q.trim();
        return clientRepository.search(term).stream().map(ClientResponse::from).toList();
    }

    public ClientResponse get(Long id) {
        return ClientResponse.from(find(id));
    }

    public ClientResponse me() {
        return ClientResponse.from(current());
    }

    @Transactional
    public ClientResponse updateMe(ClientRequest request) {
        Client client = current();
        apply(client, request);
        return ClientResponse.from(client);
    }

    @Transactional
    public ClientResponse update(Long id, ClientRequest request) {
        Client client = find(id);
        apply(client, request);
        return ClientResponse.from(client);
    }

    private void apply(Client client, ClientRequest request) {
        client.setFirstName(request.firstName().trim());
        client.setLastName(request.lastName().trim());
        client.setEmail(request.email().trim());
        client.setPhone(request.phone());
        client.setAddress(request.address());
        client.setCity(request.city());
        client.setPostalCode(request.postalCode());
        client.setCountry(request.country());
    }

    private Client current() {
        return clientRepository.findByUserId(currentUser.id())
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    private Client find(Long id) {
        return clientRepository.findById(id).orElseThrow(() -> ApiException.notFound("Client " + id + " not found"));
    }
}
