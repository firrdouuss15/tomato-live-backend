
package com.example.demo.restaurant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @InjectMocks
    private RestaurantService restaurantService;

    @Test
    void shouldCreateRestaurant() {
        RestaurantRequest request = new RestaurantRequest();
        request.setRestaurantCode("REST001");
        request.setName("Test Restaurant");
        request.setAddress("Hyderabad");
        request.setLatitude(17.385);
        request.setLongitude(78.4867);

        Restaurant saved = new Restaurant();
        saved.setRestaurantCode("REST001");
        saved.setName("Test Restaurant");

        when(restaurantRepository.existsByRestaurantCode("REST001"))
                .thenReturn(false);
        when(restaurantRepository.save(any(Restaurant.class)))
                .thenReturn(saved);

        Restaurant result = restaurantService.createRestaurant(request);

        assertEquals("REST001", result.getRestaurantCode());
        assertEquals("Test Restaurant", result.getName());

        verify(restaurantRepository).save(any(Restaurant.class));
    }

    @Test
    void shouldRejectDuplicateRestaurantCode() {
        RestaurantRequest request = new RestaurantRequest();
        request.setRestaurantCode("REST001");

        when(restaurantRepository.existsByRestaurantCode("REST001"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> restaurantService.createRestaurant(request)
        );

        verify(restaurantRepository, never()).save(any());
    }
}
