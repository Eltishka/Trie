import org.example.application.dto.request.FindRequest
import org.example.application.dto.request.Request
import org.example.application.dto.response.FindResponse
import org.example.application.dto.response.Response
import org.example.application.dto.response.ResponseStatus
import org.example.application.service.ForwardService
import org.example.application.service.child.ChildAddressSelector
import org.example.application.service.child.ChildAvailabilityService
import org.example.application.service.requestprocesser.RequestProcesserUtils
import org.example.domain.ChildNode
import org.example.domain.TrieNode
import org.example.domain.TrieNode.Companion.MAX_LEVEL
import org.example.domain.service.TrieNodeService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.anyChar
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.*

@ExtendWith(MockitoExtension::class)
class RequestProcesserUtilsTest {

    @Mock
    private lateinit var trieNodeService: TrieNodeService

    @Mock
    private lateinit var childAddressSelector: ChildAddressSelector

    @Mock
    private lateinit var forwardService: ForwardService

    @Mock
    private lateinit var childAvailabilityService: ChildAvailabilityService

    @InjectMocks
    private lateinit var requestProcesserUtils: RequestProcesserUtils

    private val TEST_PREFIX = "12345678"
    private val TEST_LEVEL = 2
    private val TEST_ADDRESS = "child-address"

    private var returnOnExceeded: () -> Response = mock()
    private var returnOnMaxLevelOwn: () -> Response = mock()
    private var returnOnNotExistingChild: (Int) -> Response = mock()
    private var forwardRequestBuilder: (String, Int) -> Request = mock()
    private var returnOnElse: () -> Response = mock()

    private val mockResponse = mock(Response::class.java)
    private val mockFindResponse = mock(FindResponse::class.java)

    @BeforeEach
    fun setUp() {
        `when`(returnOnExceeded.invoke()).thenReturn(mockResponse)
        `when`(returnOnMaxLevelOwn.invoke()).thenReturn(mockResponse)
        `when`(returnOnNotExistingChild.invoke(anyInt())).thenReturn(mockResponse)
        `when`(forwardRequestBuilder.invoke(anyString(), anyInt())).thenReturn(mock(FindRequest::class.java))
        `when`(returnOnElse.invoke()).thenReturn(mockResponse)
    }

    @Test
    fun `should return on exceeded when prefix length not equal to DOMAIN_LENGTH`() {
        // Given
        val invalidPrefix = "short"

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = invalidPrefix,
            initialLevel = TEST_LEVEL,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(returnOnExceeded, times(1)).invoke()
        verify(returnOnMaxLevelOwn, never()).invoke()
        verify(returnOnNotExistingChild, never()).invoke(anyInt())
        verify(forwardRequestBuilder, never()).invoke(anyString(), anyInt())
        verify(returnOnElse, never()).invoke()
        verifyNoInteractions(trieNodeService, childAddressSelector, forwardService, childAvailabilityService)
        assert(result == mockResponse)
    }

    @Test
    fun `should return on exceeded when initialLevel greater than MAX_LEVEL`() {
        // Given
        val invalidLevel = MAX_LEVEL + 1

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = invalidLevel,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(returnOnExceeded, times(1)).invoke()
        verify(returnOnMaxLevelOwn, never()).invoke()
        verify(returnOnNotExistingChild, never()).invoke(anyInt())
        verify(forwardRequestBuilder, never()).invoke(anyString(), anyInt())
        verify(returnOnElse, never()).invoke()
        assert(result == mockResponse)
    }

    @Test
    fun `should return on max level own when initialLevel equals MAX_LEVEL`() {
        // Given
        val maxLevel = MAX_LEVEL

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = maxLevel,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(returnOnExceeded, never()).invoke()
        verify(returnOnMaxLevelOwn, times(1)).invoke()
        verify(returnOnNotExistingChild, never()).invoke(anyInt())
        verify(forwardRequestBuilder, never()).invoke(anyString(), anyInt())
        verify(returnOnElse, never()).invoke()
        assert(result == mockResponse)
    }

    @Test
    fun `should iterate over levels and return on not existing child`() {
        // Given
        val trieNode = mock(TrieNode::class.java)
        val symbol = TEST_PREFIX[TEST_PREFIX.length - 2]
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(1))).thenReturn(null)
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(2))).thenReturn(trieNode)
        `when`(childAddressSelector.selectChild(trieNode, symbol)).thenReturn(null)

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = TEST_LEVEL,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(trieNodeService, times(2)).getTrieNode(anyString())
        verify(trieNodeService).getTrieNode(TEST_PREFIX.dropLast(1))
        verify(trieNodeService).getTrieNode(TEST_PREFIX.dropLast(2))
        verify(childAddressSelector).selectChild(trieNode, symbol)
        verify(returnOnNotExistingChild).invoke(TEST_PREFIX.dropLast(2).length + 1)
        verify(forwardService, never()).forward(anyString(), any())
        assert(result == mockResponse)
    }

    @Test
    fun `should handle UNAVAILABLE status and punish child`() {
        // Given
        val trieNode = mock(TrieNode::class.java)
        val childNode = mock(ChildNode::class.java)
        val request = mock(FindRequest::class.java)
        val symbol = TEST_PREFIX[TEST_PREFIX.length - 2]

        `when`(childNode.address).thenReturn(TEST_ADDRESS)
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(1))).thenReturn(null)
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(2))).thenReturn(trieNode)
        `when`(childAddressSelector.selectChild(trieNode, symbol)).thenReturn(childNode)
        `when`(forwardRequestBuilder.invoke(TEST_PREFIX, TEST_PREFIX.length - 2)).thenReturn(request)
        `when`(forwardService.forward(TEST_ADDRESS, request)).thenReturn(mockFindResponse)
        `when`(mockFindResponse.status).thenReturn(ResponseStatus.UNAVAILABLE, ResponseStatus.NOT_FOUND)

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = TEST_LEVEL,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(childAvailabilityService).punish(symbol, trieNode, childNode)
        verify(forwardService, times(2)).forward(TEST_ADDRESS, request)

    }

    @Test
    fun `should return successful response when child returns SUCCESS status`() {
        // Given
        val trieNode = mock(TrieNode::class.java)
        val childNode = mock(ChildNode::class.java)
        val request = mock(FindRequest::class.java)
        val successResponse = mock(FindResponse::class.java)
        val symbol = TEST_PREFIX[TEST_PREFIX.length - 2]

        `when`(childNode.address).thenReturn(TEST_ADDRESS)
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(1))).thenReturn(null)
        `when`(trieNodeService.getTrieNode(TEST_PREFIX.dropLast(2))).thenReturn(trieNode)
        `when`(childAddressSelector.selectChild(trieNode, symbol)).thenReturn(childNode)
        `when`(forwardRequestBuilder.invoke(TEST_PREFIX, TEST_PREFIX.length - 2)).thenReturn(request)
        `when`(forwardService.forward(TEST_ADDRESS, request)).thenReturn(successResponse)
        `when`(successResponse.status).thenReturn(ResponseStatus.SUCCESS)

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = TEST_LEVEL,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(childAvailabilityService, never()).punish(anyChar(), any(), any())
        verify(forwardService).forward(TEST_ADDRESS, request)
        assert(result == successResponse)
    }

    @Test
    fun `should return on else when no matching trie nodes found`() {
        // Given
        `when`(trieNodeService.getTrieNode(anyString())).thenReturn(null)

        // When
        val result = requestProcesserUtils.iterateOverLevels(
            initialPrefix = TEST_PREFIX,
            initialLevel = TEST_LEVEL,
            returnOnExceeded = returnOnExceeded,
            returnOnMaxLevelOwn = returnOnMaxLevelOwn,
            returnOnNotExistingChild = returnOnNotExistingChild,
            forwardRequestBuilder = forwardRequestBuilder,
            returnOnElse = returnOnElse
        )

        // Then
        verify(returnOnElse, times(1)).invoke()
        verify(returnOnExceeded, never()).invoke()
        verify(returnOnMaxLevelOwn, never()).invoke()
        verify(returnOnNotExistingChild, never()).invoke(anyInt())
        assert(result == mockResponse)
    }
}